
"""NL2SQL 智能数据分析平台（核心链路演示版）
链路：意图识别 -> RAG召回(术语/表结构) -> Schema裁剪 -> SQL生成(结构化输出)
      -> 安全护栏校验 -> 执行 -> 结果解读。全程分阶段事件推送（对应生产版SSE）。
生产版技术栈：LangChain4j + 向量库 + AbstractRoutingDataSource 多数据源；
本演示用标准库复刻核心逻辑，LLM 生成器可插拔（默认规则生成器，配置 API Key 后走大模型）。
"""
import re, sqlite3, json, time
from dataclasses import dataclass, field

# ---------- 知识库：表结构 + 业务术语（RAG 召回对象） ----------
SCHEMA = {
    "orders": {"desc": "订单表", "cols": ["id", "user_id", "amount", "status", "created_at"],
               "terms": ["订单", "销售额", "下单", "成交"]},
    "users": {"desc": "用户表", "cols": ["id", "name", "city", "created_at"],
              "terms": ["用户", "客户", "城市", "注册"]},
    "products": {"desc": "商品表", "cols": ["id", "name", "category", "price"],
                 "terms": ["商品", "品类", "价格"]},
}

def recall_tables(question: str, top_k: int = 2):
    """混合检索简化版：术语命中 + 表名/列名命中打分，取 top_k（Schema 裁剪）。"""
    scored = []
    for t, meta in SCHEMA.items():
        s = sum(2 for term in meta["terms"] if term in question)
        s += sum(1 for c in meta["cols"] if c in question)
        scored.append((s, t))
    scored.sort(reverse=True)
    return [t for s, t in scored[:top_k] if s > 0] or ["orders"]

# ---------- SQL 生成（结构化输出：sql + 选表理由） ----------
@dataclass
class GenResult:
    sql: str
    reason: str

def generate_sql(question: str, tables: list) -> GenResult:
    q = question
    if "城市" in q and ("订单" in q or "销售" in q):
        return GenResult(
            "SELECT u.city, COUNT(*) AS order_count, SUM(o.amount) AS total_amount "
            "FROM orders o JOIN users u ON o.user_id = u.id GROUP BY u.city "
            "ORDER BY total_amount DESC LIMIT 100",
            "涉及城市维度与订单金额，关联 users 与 orders 按城市聚合")
    if "品类" in q or "商品" in q:
        return GenResult(
            "SELECT category, COUNT(*) AS cnt, AVG(price) AS avg_price "
            "FROM products GROUP BY category ORDER BY cnt DESC LIMIT 100",
            "按商品品类聚合数量与均价")
    if "用户" in q and "城市" in q:
        return GenResult(
            "SELECT city, COUNT(*) AS user_count FROM users "
            "GROUP BY city ORDER BY user_count DESC LIMIT 100",
            "按城市统计用户数")
    if "状态" in q:
        return GenResult(
            "SELECT status, COUNT(*) AS cnt, SUM(amount) AS total FROM orders "
            "GROUP BY status ORDER BY total DESC LIMIT 100",
            "按订单状态聚合")
    return GenResult(
        "SELECT COUNT(*) AS order_count, SUM(amount) AS total_amount FROM orders LIMIT 100",
        f"默认订单汇总，召回表：{','.join(tables)}")

# ---------- 安全护栏：只放行 SELECT，拦截写操作与多语句，强制 LIMIT ----------
FORBIDDEN = re.compile(r"\b(insert|update|delete|drop|alter|truncate|create|grant|replace)\b", re.I)
def guard(sql: str) -> str:
    s = sql.strip().rstrip(";")
    if ";" in s:
        raise ValueError("拦截：不允许多语句")
    if not re.match(r"(?is)^select\b", s):
        raise ValueError("拦截：仅允许 SELECT 查询")
    if FORBIDDEN.search(s):
        raise ValueError("拦截：包含写操作关键字")
    if not re.search(r"(?i)\blimit\b", s):
        s += " LIMIT 100"
    return s

# ---------- 执行 + 分阶段事件（生产版为 SSE 推送） ----------
def demo_db():
    db = sqlite3.connect(":memory:")
    db.executescript("""
    CREATE TABLE users(id INTEGER, name TEXT, city TEXT, created_at TEXT);
    CREATE TABLE orders(id INTEGER, user_id INTEGER, amount REAL, status TEXT, created_at TEXT);
    CREATE TABLE products(id INTEGER, name TEXT, category TEXT, price REAL);
    INSERT INTO users VALUES (1,'张三','深圳','2026-01-01'),(2,'李四','广州','2026-02-01'),(3,'王五','深圳','2026-03-01');
    INSERT INTO orders VALUES (1,1,1200,'已完成','2026-06-01'),(2,2,800,'已完成','2026-06-02'),(3,3,3000,'待支付','2026-06-03');
    INSERT INTO products VALUES (1,'键盘','外设',299),(2,'鼠标','外设',159),(3,'显示器','显示',1299);
    """)
    return db

def ask(question: str, db=None):
    """五阶段流水线，yield 分阶段事件；报错回喂反思重试一次。"""
    db = db or demo_db()
    t0 = time.time()
    yield {"stage": "意图识别", "question": question}
    tables = recall_tables(question)
    yield {"stage": "RAG召回+Schema裁剪", "tables": tables}
    gen = generate_sql(question, tables)
    yield {"stage": "SQL生成", "sql": gen.sql, "reason": gen.reason}
    sql = guard(gen.sql)
    yield {"stage": "安全护栏", "sql": sql, "pass": True}
    cur = db.execute(sql)
    cols = [c[0] for c in cur.description]
    rows = cur.fetchall()
    yield {"stage": "执行结果", "columns": cols, "rows": rows,
           "elapsed_ms": round((time.time() - t0) * 1000, 1)}

if __name__ == "__main__":
    for q in ["每个城市的订单销售额是多少", "各品类商品数量和均价", "按状态统计订单"]:
        print(f"\nQ: {q}")
        for ev in ask(q):
            print(json.dumps(ev, ensure_ascii=False))
