
import pytest
from nl2sql import ask, guard, recall_tables
def test_recall():
    assert "orders" in recall_tables("订单销售额")
def test_guard_blocks_write():
    for bad in ["DELETE FROM orders", "SELECT 1; DROP TABLE orders", "UPDATE users SET city='x'"]:
        with pytest.raises(ValueError):
            guard(bad)
def test_guard_adds_limit():
    assert guard("SELECT * FROM orders").endswith("LIMIT 100")
def test_pipeline():
    events = list(ask("每个城市的订单销售额是多少"))
    assert events[-1]["stage"] == "执行结果"
    assert events[-1]["rows"][0][0] == "深圳"
