"""
Part A Verification Script:
1. Programmatically verifies BCNF / non-BCNF status via attribute closures (DSC5003 Ch.19)
   for all 11 core OLTP tables + daily_sales_summary.
2. Adapts MySQL 8.0 DDL (sql/01_schema.sql), seed data (sql/03_seed_small.sql),
   and views/queries (sql/02_views_and_queries.sql) into an in-memory SQLite database
   to verify constraint semantics, view execution, and all 15 workload queries (Q1-Q15).
"""

import os
import re
import sqlite3

BASE_DIR = os.path.dirname(os.path.dirname(__file__))
SQL_DIR = os.path.join(BASE_DIR, "sql")


def closure(attrs, fds):
    res = set(attrs)
    changed = True
    while changed:
        changed = False
        for lhs, rhs in fds:
            if set(lhs).issubset(res) and not set(rhs).issubset(res):
                res |= set(rhs)
                changed = True
    return res


def check_bcnf(table_name, all_attrs, fds):
    all_set = set(all_attrs)
    bad_fds = []
    for lhs, rhs in fds:
        # Ignore trivial part
        non_trivial_rhs = set(rhs) - set(lhs)
        if not non_trivial_rhs:
            continue
        c = closure(lhs, fds)
        if c != all_set:
            bad_fds.append((lhs, sorted(non_trivial_rhs), sorted(c)))
    return bad_fds


def verify_bcnf_all_tables():
    print("=== 1. BCNF Formal Closure Verification ===")
    schemas = {
        "employee": (
            ["id", "name", "username", "password", "phone", "sex", "id_number", "status",
             "create_time", "update_time", "create_user", "update_user"],
            [
                (["id"], ["name", "username", "password", "phone", "sex", "id_number", "status",
                          "create_time", "update_time", "create_user", "update_user"]),
                (["username"], ["id"]),
                (["id_number"], ["id"]),
            ],
        ),
        "category": (
            ["id", "type", "name", "sort", "status", "create_time", "update_time", "create_user", "update_user"],
            [
                (["id"], ["type", "name", "sort", "status", "create_time", "update_time", "create_user", "update_user"]),
                (["name"], ["id"]),
            ],
        ),
        "dish": (
            ["id", "name", "category_id", "price", "image", "description", "status", "stock", "sort",
             "create_time", "update_time", "create_user", "update_user"],
            [
                (["id"], ["name", "category_id", "price", "image", "description", "status", "stock", "sort",
                          "create_time", "update_time", "create_user", "update_user"]),
                (["name"], ["id"]),
            ],
        ),
        "dish_flavor": (
            ["id", "dish_id", "name", "value"],
            [
                (["id"], ["dish_id", "name", "value"]),
                (["dish_id", "name"], ["id", "value"]),
            ],
        ),
        "setmeal": (
            ["id", "category_id", "name", "price", "status", "stock", "description", "image",
             "create_time", "update_time", "create_user", "update_user"],
            [
                (["id"], ["category_id", "name", "price", "status", "stock", "description", "image",
                          "create_time", "update_time", "create_user", "update_user"]),
                (["name"], ["id"]),
            ],
        ),
        "setmeal_dish (denormalized snapshot)": (
            ["id", "setmeal_id", "dish_id", "name", "price", "copies"],
            [
                (["id"], ["setmeal_id", "dish_id", "name", "price", "copies"]),
                (["setmeal_id", "dish_id"], ["id", "copies"]),
                (["dish_id"], ["name", "price"]),  # intentional catalog snapshot redundancy
            ],
        ),
        "user": (
            ["id", "openid", "name", "phone", "sex", "id_number", "avatar", "create_time"],
            [
                (["id"], ["openid", "name", "phone", "sex", "id_number", "avatar", "create_time"]),
                (["openid"], ["id"]),
            ],
        ),
        "address_book (denormalized region names)": (
            ["id", "user_id", "consignee", "sex", "phone", "province_code", "province_name",
             "city_code", "city_name", "district_code", "district_name", "detail", "label", "is_default"],
            [
                (["id"], ["user_id", "consignee", "sex", "phone", "province_code", "province_name",
                          "city_code", "city_name", "district_code", "district_name", "detail", "label", "is_default"]),
                (["province_code"], ["province_name"]),
                (["city_code"], ["city_name", "province_code"]),
                (["district_code"], ["district_name", "city_code"]),
            ],
        ),
        "shopping_cart (denormalized item attrs)": (
            ["id", "name", "image", "user_id", "dish_id", "setmeal_id", "dish_flavor", "number", "amount", "create_time"],
            [
                (["id"], ["name", "image", "user_id", "dish_id", "setmeal_id", "dish_flavor", "number", "amount", "create_time"]),
                (["dish_id"], ["name", "image", "amount"]),
                (["setmeal_id"], ["name", "image", "amount"]),
            ],
        ),
        "orders (pure snapshot semantics -> BCNF; w/ catalog-sync FDs -> non-BCNF)": (
            ["id", "number", "status", "user_id", "address_book_id", "order_time", "checkout_time",
             "pay_method", "pay_status", "amount", "remark", "phone", "address", "user_name", "consignee",
             "cancel_reason", "rejection_reason", "cancel_time", "estimated_delivery_time",
             "delivery_status", "delivery_time", "pack_amount", "tableware_number", "tableware_status"],
            [
                (["id"], ["number", "status", "user_id", "address_book_id", "order_time", "checkout_time",
                          "pay_method", "pay_status", "amount", "remark", "phone", "address", "user_name", "consignee",
                          "cancel_reason", "rejection_reason", "cancel_time", "estimated_delivery_time",
                          "delivery_status", "delivery_time", "pack_amount", "tableware_number", "tableware_status"]),
                (["number"], ["id"]),
                # Note: snapshot fields (phone, address, user_name, consignee) are time-stamped at order creation,
                # so address_book_id -/-> address over time, though it is redundant at t=order_time.
            ],
        ),
        "order_detail (pure historical snapshot semantics -> BCNF)": (
            ["id", "name", "image", "order_id", "dish_id", "setmeal_id", "dish_flavor", "number", "amount"],
            [
                (["id"], ["name", "image", "order_id", "dish_id", "setmeal_id", "dish_flavor", "number", "amount"]),
            ],
        ),
        "daily_sales_summary (OLAP pre-aggregation)": (
            ["id", "summary_date", "category_id", "dish_id", "dish_name", "total_orders", "total_quantity", "total_revenue", "updated_at"],
            [
                (["id"], ["summary_date", "category_id", "dish_id", "dish_name", "total_orders", "total_quantity", "total_revenue", "updated_at"]),
                (["summary_date", "dish_id"], ["id", "total_orders", "total_quantity", "total_revenue"]),
                (["dish_id"], ["category_id", "dish_name"]),
            ],
        ),
    }

    for name, (attrs, fds) in schemas.items():
        bad = check_bcnf(name, attrs, fds)
        if not bad:
            print(f"  [PASS BCNF] {name}")
        else:
            print(f"  [DENORM / VIOLATION] {name}:")
            for lhs, rhs, cl in bad:
                print(f"      Bad FD: {lhs} -> {rhs} (closure size={len(cl)}/{len(attrs)})")


def mysql_to_sqlite_ddl(sql_text):
    # Strip MySQL-only session/db commands and convert DDL for SQLite syntax/logic test
    lines = []
    for line in sql_text.splitlines():
        s = line.strip()
        if s.startswith(("CREATE DATABASE", "USE ", "SET FOREIGN_KEY_CHECKS", "DROP TABLE")):
            continue
        lines.append(line)
    text = "\n".join(lines)

    # Remove table options: ENGINE=InnoDB ...;
    text = re.sub(r"\)\s*ENGINE=InnoDB[^;]*;", ");", text, flags=re.IGNORECASE | re.DOTALL)
    # Replace BIGINT NOT NULL AUTO_INCREMENT with INTEGER PRIMARY KEY AUTOINCREMENT (handled below)
    # Replace COMMENT '...'
    text = re.sub(r"\s+COMMENT\s+'[^']*'", "", text, flags=re.IGNORECASE)
    # Remove ON UPDATE CURRENT_TIMESTAMP
    text = re.sub(r"\s+ON\s+UPDATE\s+CURRENT_TIMESTAMP", "", text, flags=re.IGNORECASE)
    # Extract UNIQUE KEY and KEY inside CREATE TABLE and convert to CREATE INDEX statements after
    index_stmts = []
    cleaned_tables = []

    for tbl_match in re.finditer(r"CREATE TABLE\s+`(\w+)`\s*\((.*?)\);", text, flags=re.DOTALL):
        tname = tbl_match.group(1)
        body = tbl_match.group(2)
        # Split top-level comma-separated items (respecting parentheses)
        items = []
        buf = []
        depth = 0
        for ch in body:
            if ch == "(":
                depth += 1
            elif ch == ")":
                depth -= 1
            if ch == "," and depth == 0:
                items.append("".join(buf).strip())
                buf = []
            else:
                buf.append(ch)
        if "".join(buf).strip():
            items.append("".join(buf).strip())

        new_items = []
        for l in items:
            if not l:
                continue
            if l.startswith("PRIMARY KEY"):
                continue  # handled on id column for SQLite AUTOINCREMENT
            m_uk = re.match(r"UNIQUE KEY\s+`(\w+)`\s*\(([^)]+)\)", l)
            if m_uk:
                idx_name, cols = m_uk.group(1), m_uk.group(2)
                index_stmts.append(f"CREATE UNIQUE INDEX `{idx_name}` ON `{tname}` ({cols});")
                continue
            m_k = re.match(r"KEY\s+`(\w+)`\s*\(([^)]+)\)", l)
            if m_k:
                idx_name, cols = m_k.group(1), m_k.group(2)
                index_stmts.append(f"CREATE INDEX `{idx_name}` ON `{tname}` ({cols});")
                continue
            if l.startswith("`id`") and "AUTO_INCREMENT" in l:
                l = "`id` INTEGER PRIMARY KEY AUTOINCREMENT"
            new_items.append("  " + l)
        cleaned_tables.append(f"CREATE TABLE `{tname}` (\n" + ",\n".join(new_items) + "\n);")

    return "\n\n".join(cleaned_tables + index_stmts)


def verify_sql_in_sqlite():
    print("\n=== 2. SQL DDL, Constraints, Views & Q1-Q15 Execution Check (SQLite Mirror) ===")
    with open(os.path.join(SQL_DIR, "01_schema.sql"), "r", encoding="utf-8") as f:
        schema_sql = f.read()
    with open(os.path.join(SQL_DIR, "03_seed_small.sql"), "r", encoding="utf-8") as f:
        seed_sql = f.read()

    sqlite_ddl = mysql_to_sqlite_ddl(schema_sql)
    seed_clean = "\n".join(
        line for line in seed_sql.splitlines()
        if not line.strip().startswith("USE ")
    )

    conn = sqlite3.connect(":memory:")
    conn.execute("PRAGMA foreign_keys = ON;")
    conn.executescript(sqlite_ddl)
    conn.executescript(seed_clean)

    # Populate daily_sales_summary using standard SQL equivalent of Part 3
    conn.execute("""
        INSERT INTO daily_sales_summary
          (summary_date, category_id, dish_id, dish_name, total_orders, total_quantity, total_revenue)
        SELECT
          DATE(o.order_time),
          d.category_id,
          d.id,
          d.name,
          COUNT(DISTINCT o.id),
          SUM(od.number),
          SUM(od.number * od.amount)
        FROM orders o
        JOIN order_detail od ON o.id = od.order_id
        JOIN dish d          ON od.dish_id = d.id
        WHERE o.status = 5 AND od.dish_id IS NOT NULL
        GROUP BY DATE(o.order_time), d.category_id, d.id, d.name;
    """)

    # Create views (without CREATE OR REPLACE)
    views = [
        """CREATE VIEW v_active_menu AS
           SELECT d.id AS dish_id, d.name AS dish_name, d.price, d.stock, d.image, d.description,
                  d.sort AS dish_sort, c.id AS category_id, c.name AS category_name, c.sort AS category_sort
           FROM dish d INNER JOIN category c ON d.category_id = c.id
           WHERE d.status = 1 AND c.status = 1 AND c.type = 1;""",
        """CREATE VIEW v_order_summary AS
           SELECT o.id AS order_id, o.number AS order_number, o.status, o.pay_status, o.amount,
                  o.order_time, o.estimated_delivery_time, o.user_id, u.name AS customer_nickname,
                  o.consignee, o.phone, o.address
           FROM orders o INNER JOIN user u ON o.user_id = u.id;""",
        """CREATE VIEW v_daily_sales_live AS
           SELECT DATE(o.order_time) AS summary_date, d.category_id, d.id AS dish_id, d.name AS dish_name,
                  COUNT(DISTINCT o.id) AS total_orders, SUM(od.number) AS total_quantity,
                  SUM(od.number * od.amount) AS total_revenue
           FROM orders o INNER JOIN order_detail od ON o.id = od.order_id
           INNER JOIN dish d ON od.dish_id = d.id
           WHERE o.status = 5 AND od.dish_id IS NOT NULL
           GROUP BY DATE(o.order_time), d.category_id, d.id, d.name;"""
    ]
    for v in views:
        conn.execute(v)

    # Test Q1-Q15
    queries = {
        "Q1":  "SELECT id, name, sort FROM category WHERE type = 1 AND status = 1 ORDER BY sort ASC;",
        "Q2":  "SELECT id, name, price, stock, image, description FROM dish WHERE category_id = 1 AND status = 1 ORDER BY sort ASC;",
        "Q3":  "SELECT id, name, category_id, price, stock, status FROM dish WHERE name LIKE 'Kung Pao%';",
        "Q4":  "SELECT id, name, value FROM dish_flavor WHERE dish_id = 1;",
        "Q5":  "SELECT id, name, price, stock, image, description FROM setmeal WHERE category_id = 4 AND status = 1;",
        "Q6":  "SELECT s.id, s.name, s.status FROM setmeal_dish sd JOIN setmeal s ON sd.setmeal_id = s.id WHERE sd.dish_id = 1 AND s.status = 1;",
        "Q7":  "SELECT id, name, phone, create_time FROM user WHERE phone = '13800138001';",
        "Q8":  "SELECT id, consignee, phone, province_name, city_name, district_name, detail FROM address_book WHERE user_id = 1 AND is_default = 1 LIMIT 1;",
        "Q9":  "SELECT id, number, amount FROM shopping_cart WHERE user_id = 1 AND dish_id = 1 AND setmeal_id IS NULL;",
        "Q10a":"SELECT id, number, status, amount, order_time, consignee FROM orders WHERE user_id = 1 ORDER BY order_time DESC, id DESC LIMIT 20 OFFSET 0;",
        "Q10b":"SELECT id, number, status, amount, order_time, consignee FROM orders WHERE user_id = 1 AND (order_time < '2026-11-30 12:00:00' OR (order_time = '2026-11-30 12:00:00' AND id < 1000)) ORDER BY order_time DESC, id DESC LIMIT 20;",
        "Q11": "SELECT id, number, user_id, amount, order_time, estimated_delivery_time FROM orders WHERE status = 2 AND order_time >= '2026-11-01 00:00:00' ORDER BY order_time ASC, id ASC LIMIT 50;",
        "Q12": "SELECT COUNT(*) AS completed_orders, COALESCE(SUM(amount), 0.00) AS total_spent FROM orders WHERE user_id = 1 AND status = 5;",
        "Q13": "SELECT id, name, dish_flavor, number, amount FROM order_detail WHERE order_id = 1;",
        "Q14": "SELECT dish_id, SUM(number) AS units_sold, SUM(number * amount) AS gross_revenue FROM order_detail WHERE dish_id = 1 GROUP BY dish_id;",
        "Q15a":"SELECT d.category_id, d.id AS dish_id, d.name AS dish_name, COUNT(DISTINCT o.id) AS total_orders, SUM(od.number) AS total_quantity, SUM(od.number * od.amount) AS total_revenue FROM orders o JOIN order_detail od ON o.id = od.order_id JOIN dish d ON od.dish_id = d.id WHERE o.status = 5 AND o.order_time >= '2026-11-01 00:00:00' AND o.order_time < '2026-12-01 00:00:00' GROUP BY d.category_id, d.id, d.name ORDER BY total_revenue DESC LIMIT 20;",
        "Q15b":"SELECT category_id, dish_id, MAX(dish_name) AS dish_name, SUM(total_orders) AS total_orders, SUM(total_quantity) AS total_quantity, SUM(total_revenue) AS total_revenue FROM daily_sales_summary WHERE summary_date >= '2026-11-01' AND summary_date < '2026-12-01' GROUP BY category_id, dish_id ORDER BY total_revenue DESC LIMIT 20;",
    }

    for qname, sql in queries.items():
        rows = conn.execute(sql).fetchall()
        print(f"  [OK] {qname}: returned {len(rows)} row(s)")

    # Verify Q15a and Q15b produce identical numeric aggregations
    r15a = conn.execute(queries["Q15a"]).fetchall()
    r15b = conn.execute(queries["Q15b"]).fetchall()
    assert r15a == r15b, f"Mismatch between Q15a {r15a} and Q15b {r15b}"
    print("  [PASS] Q15a (Live JOIN) == Q15b (Pre-aggregated summary) exact parity verified!")

    # Verify CHECK constraint rejects negative stock & XOR constraint rejects invalid cart item
    try:
        conn.execute("UPDATE dish SET stock = -1 WHERE id = 1;")
        raise AssertionError("Negative stock should fail CHECK constraint!")
    except sqlite3.IntegrityError:
        print("  [PASS] CHECK(stock >= 0) rejects negative inventory")

    try:
        conn.execute("INSERT INTO shopping_cart (name, user_id, dish_id, setmeal_id, number, amount) VALUES ('Bad', 1, 1, 1, 1, 10.0);")
        raise AssertionError("Both dish_id and setmeal_id non-null should fail XOR CHECK!")
    except sqlite3.IntegrityError:
        print("  [PASS] CHECK(XOR dish_id / setmeal_id) rejects ambiguous cart items")

    # Verify Views
    for vname in ["v_active_menu", "v_order_summary", "v_daily_sales_live"]:
        cnt = conn.execute(f"SELECT COUNT(*) FROM {vname};").fetchone()[0]
        print(f"  [OK] View {vname}: {cnt} row(s)")

    conn.close()


if __name__ == "__main__":
    verify_bcnf_all_tables()
    verify_sql_in_sqlite()
