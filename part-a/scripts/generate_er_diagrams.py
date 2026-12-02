import os
import matplotlib.pyplot as plt
import matplotlib.patches as patches
from matplotlib.patches import FancyBboxPatch, Polygon

OUT_DIR = os.path.join(os.path.dirname(os.path.dirname(__file__)), "figures")
os.makedirs(OUT_DIR, exist_ok=True)


def draw_chen_er():
    """
    Render a DSC5003-compliant Chen ER Diagram (RG / Lecture 1 notation):
      - Single rectangle: Strong Entity Set
      - Double rectangle: Weak Entity Set
      - Diamond (double diamond for identifying relationship)
      - Double line: Total participation
      - Arrowhead (->): Key constraint (at most one)
      - Ovals: Key & key descriptive attributes (underlined PK, dashed partial key)
    """
    fig, ax = plt.subplots(figsize=(18, 11.5), dpi=220)
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 68)
    ax.axis("off")
    fig.patch.set_facecolor("#FFFFFF")

    # Title
    ax.text(
        50, 65.5,
        "Conceptual ER Diagram — Online Food Delivery System (Chen / RG Notation)",
        ha="center", va="center", fontsize=15, fontweight="bold", color="#1E293B"
    )
    ax.text(
        50, 63.3,
        "10 Entity Sets (6 Strong, 4 Weak) & M:N Relationship Set (setmeal_dish) -> 11 Core OLTP Tables",
        ha="center", va="center", fontsize=10, color="#475569"
    )

    def draw_entity(cx, cy, w, h, label, weak=False, color="#E0F2FE", edge="#0369A1"):
        rect = FancyBboxPatch(
            (cx - w / 2, cy - h / 2), w, h,
            boxstyle="round,pad=0.15,rounding_size=0.4",
            facecolor=color, edgecolor=edge, linewidth=2.0, zorder=4
        )
        ax.add_patch(rect)
        if weak:
            inner = FancyBboxPatch(
                (cx - w / 2 + 0.45, cy - h / 2 + 0.45), w - 0.9, h - 0.9,
                boxstyle="round,pad=0.1,rounding_size=0.3",
                facecolor="none", edgecolor=edge, linewidth=1.2, zorder=5
            )
            ax.add_patch(inner)
        ax.text(cx, cy, label, ha="center", va="center",
                fontsize=10.5, fontweight="bold", color="#0F172A", zorder=6)

    def draw_diamond(cx, cy, rx, ry, label, identifying=False, color="#FEF3C7", edge="#B45309"):
        pts = [(cx, cy + ry), (cx + rx, cy), (cx, cy - ry), (cx - rx, cy)]
        poly = Polygon(pts, closed=True, facecolor=color, edgecolor=edge, linewidth=1.8, zorder=4)
        ax.add_patch(poly)
        if identifying:
            pts2 = [(cx, cy + ry - 0.55), (cx + rx - 0.85, cy),
                    (cx, cy - ry + 0.55), (cx - rx + 0.85, cy)]
            poly2 = Polygon(pts2, closed=True, facecolor="none", edgecolor=edge, linewidth=1.1, zorder=5)
            ax.add_patch(poly2)
        ax.text(cx, cy, label, ha="center", va="center",
                fontsize=8.6, fontweight="bold", color="#78350F", zorder=6)

    def draw_attr(cx, cy, target_x, target_y, label, pk=False, partial=False):
        ax.plot([cx, target_x], [cy, target_y], color="#64748B", lw=1.0, zorder=1)
        ell = patches.Ellipse((cx, cy), width=len(label) * 0.68 + 2.4, height=2.4,
                              facecolor="#F8FAFC", edgecolor="#64748B", linewidth=1.0, zorder=3)
        ax.add_patch(ell)
        ax.text(cx, cy, label, ha="center", va="center",
                fontsize=8.0, fontweight=("bold" if (pk or partial) else "normal"),
                color="#0F172A", zorder=5)
        if pk:
            hw = len(label) * 0.28
            ax.plot([cx - hw, cx + hw], [cy - 0.55, cy - 0.55], color="#0F172A", lw=1.1, zorder=6)
        elif partial:
            hw = len(label) * 0.28
            ax.plot([cx - hw, cx + hw], [cy - 0.55, cy - 0.55], color="#0F172A", lw=1.1, ls="--", zorder=6)

    def connect(p1, p2, total=False, arrow_to=None, label=None, label_offset=(0, 1.0)):
        x1, y1 = p1
        x2, y2 = p2
        dx, dy = x2 - x1, y2 - y1
        length = (dx ** 2 + dy ** 2) ** 0.5 or 1.0
        nx, ny = -dy / length * 0.22, dx / length * 0.22

        if total:
            ax.plot([x1 + nx, x2 + nx], [y1 + ny, y2 + ny], color="#334155", lw=1.4, zorder=2)
            ax.plot([x1 - nx, x2 - nx], [y1 - ny, y2 - ny], color="#334155", lw=1.4, zorder=2)
        else:
            ax.plot([x1, x2], [y1, y2], color="#334155", lw=1.5, zorder=2)

        if arrow_to == "p2":
            ax.annotate("", xy=(x2, y2), xytext=(x1, y1),
                        arrowprops=dict(arrowstyle="-|>,head_width=0.45,head_length=0.7",
                                        color="#0F172A", lw=1.6), zorder=3)
        elif arrow_to == "p1":
            ax.annotate("", xy=(x1, y1), xytext=(x2, y2),
                        arrowprops=dict(arrowstyle="-|>,head_width=0.45,head_length=0.7",
                                        color="#0F172A", lw=1.6), zorder=3)

        if label:
            mx, my = (x1 + x2) / 2 + label_offset[0], (y1 + y2) / 2 + label_offset[1]
            ax.text(mx, my, label, ha="center", va="center",
                    fontsize=8.5, fontweight="bold", color="#DC2626",
                    bbox=dict(boxstyle="round,pad=0.15", facecolor="white", edgecolor="none", alpha=0.85),
                    zorder=7)

    # --- Entity Positions ---
    # Top row: Merchant Catalog Management
    EMP = (14, 51)
    CAT = (48, 51)
    DISH = (48, 34)
    FLAV = (82, 34)
    SETM = (18, 34)

    # Bottom row: Customer Ordering Flow
    USER = (18, 12)
    ADDR = (48, 8)
    CART = (48, 20)
    ORD = (76, 12)
    ODET = (86, 23)  # shifted neatly

    # Let's refine coordinates for zero overlap & clean orthogonality
    EMP  = (14, 53)
    CAT  = (50, 53)
    DISH = (50, 35)
    FLAV = (84, 35)
    SETM = (14, 35)

    USER = (14, 13)
    ADDR = (46, 7)
    CART = (46, 21)
    ORD  = (76, 11)
    ODET = (86, 24)

    # Draw Entities
    draw_entity(*EMP,  13, 5.2, "Employee", weak=False)
    draw_entity(*CAT,  13, 5.2, "Category", weak=False)
    draw_entity(*DISH, 13, 5.2, "Dish",     weak=False)
    draw_entity(*FLAV, 14, 5.2, "Dish_Flavor", weak=True, color="#FCE7F3", edge="#9D174D")
    draw_entity(*SETM, 13, 5.2, "Setmeal",  weak=False)

    draw_entity(*USER, 13, 5.2, "User",     weak=False)
    draw_entity(*ADDR, 14, 5.2, "Address_Book", weak=True, color="#FCE7F3", edge="#9D174D")
    draw_entity(*CART, 14, 5.2, "Shopping_Cart", weak=True, color="#FCE7F3", edge="#9D174D")
    draw_entity(*ORD,  13, 5.2, "Orders",   weak=False)
    draw_entity(*ODET, 14, 5.2, "Order_Detail", weak=True, color="#FCE7F3", edge="#9D174D")

    # Key Attributes (cleanly placed without crowding)
    draw_attr(6,  59.5, 10, 55.6, "id", pk=True)
    draw_attr(15, 60.0, 14, 55.6, "username")
    draw_attr(24, 59.5, 18, 55.6, "status")

    draw_attr(43, 60.0, 47, 55.6, "id", pk=True)
    draw_attr(53, 60.0, 51, 55.6, "type")
    draw_attr(61, 59.5, 55, 55.6, "name")

    draw_attr(40, 40.5, 45, 37.6, "id", pk=True)
    draw_attr(59, 40.5, 55, 37.6, "price, stock")

    draw_attr(84, 42.0, 84, 37.6, "id / name", partial=True)
    draw_attr(94, 40.0, 89, 37.6, "value")

    draw_attr(5,  42.0, 10, 37.6, "id", pk=True)
    draw_attr(15, 42.0, 14, 37.6, "price, stock")

    draw_attr(5,  19.0, 10, 15.6, "id", pk=True)
    draw_attr(14, 5.5,  14, 10.4, "openid")

    draw_attr(46, 1.8,  46, 4.4, "id", partial=True)
    draw_attr(59, 2.5,  52, 4.8, "is_default")

    draw_attr(36, 26.2, 42, 23.6, "id / number", partial=True)

    draw_attr(70, 4.5,  74, 8.4, "id", pk=True)
    draw_attr(84, 4.5,  79, 8.4, "number, amount")

    draw_attr(94, 29.5, 89, 26.6, "id", partial=True)

    # Relationships (Diamonds)
    R_MANAGES_CAT  = (32, 53)
    R_CAT_DISH     = (50, 44.5)
    R_CAT_SETM     = (32, 44)
    R_DISH_FLAV    = (67.5, 35)
    R_SETM_DISH    = (31.5, 35)

    R_USER_ADDR    = (30, 7)
    R_USER_CART    = (30, 21)
    R_USER_ORD     = (45, 13.5)
    R_ORD_ADDR     = (62, 7)
    R_ORD_DETAIL   = (83, 17.5)
    R_DISH_CART    = (50, 28)
    R_DISH_ODET    = (68, 27)

    draw_diamond(*R_MANAGES_CAT, 5.5, 2.7, "Maintains")
    draw_diamond(*R_CAT_DISH,    5.8, 2.6, "Classifies")
    draw_diamond(*R_CAT_SETM,    5.8, 2.6, "Groups")
    draw_diamond(*R_DISH_FLAV,   6.0, 2.7, "Has_Flavor", identifying=True)
    draw_diamond(*R_SETM_DISH,   6.2, 2.9, "Setmeal_Dish")

    draw_diamond(*R_USER_ADDR,   5.5, 2.6, "Owns_Addr", identifying=True)
    draw_diamond(*R_USER_CART,   5.5, 2.6, "Has_Cart",  identifying=True)
    draw_diamond(*R_USER_ORD,    5.5, 2.6, "Places")
    draw_diamond(*R_ORD_ADDR,    5.5, 2.6, "Ships_To")
    draw_diamond(*R_ORD_DETAIL,  5.8, 2.7, "Contains",  identifying=True)
    draw_diamond(*R_DISH_CART,   5.2, 2.4, "Cart_Item")
    draw_diamond(*R_DISH_ODET,   5.5, 2.4, "Snap_Dish")

    # Descriptive attr on M:N Setmeal_Dish
    draw_attr(31.5, 29.0, 31.5, 32.1, "copies, price")

    # Connections with RG Key (arrow) & Participation (double line) constraints
    # Employee 1:N Category (Maintains)
    connect((20.5, 53), (26.5, 53), total=False, label="1", label_offset=(0, 1.3))
    connect((37.5, 53), (43.5, 53), total=False, arrow_to="p1", label="N", label_offset=(0, 1.3))

    # Category 1:N Dish (Classifies) - Dish total participation
    connect((50, 50.4), (50, 47.1), total=False, label="1", label_offset=(1.5, 0))
    connect((50, 41.9), (50, 37.6), total=True, arrow_to="p1", label="N", label_offset=(1.5, 0))

    # Category 1:N Setmeal (Groups) - Setmeal total participation
    connect((43.5, 51.2), (36.8, 45.2), total=False, label="1", label_offset=(-1.5, 0.8))
    connect((27.2, 42.8), (19.5, 37.6), total=True, arrow_to="p1", label="N", label_offset=(-1.5, 0.8))

    # Dish 1:N Dish_Flavor (Weak Entity -> Total + Arrow to relationship)
    connect((56.5, 35), (61.5, 35), total=False, label="1", label_offset=(0, 1.3))
    connect((77.0, 35), (73.5, 35), total=True, arrow_to="p2", label="N", label_offset=(0, 1.3))

    # Setmeal M:N Dish (Setmeal_Dish)
    connect((20.5, 35), (25.3, 35), total=False, label="M", label_offset=(0, 1.3))
    connect((37.7, 35), (43.5, 35), total=False, label="N", label_offset=(0, 1.3))

    # User 1:N Address_Book
    connect((20.5, 11.2), (24.8, 7.6), total=False, label="1", label_offset=(-0.8, 1.2))
    connect((39.0, 7.0),  (35.5, 7.0), total=True, arrow_to="p2", label="N", label_offset=(0, 1.3))

    # User 1:N Shopping_Cart
    connect((20.5, 15.0), (25.0, 20.4), total=False, label="1", label_offset=(-1.2, 0.9))
    connect((39.0, 21.0), (35.5, 21.0), total=True, arrow_to="p2", label="N", label_offset=(0, 1.3))

    # User 1:N Orders
    connect((20.5, 13.0), (39.5, 13.5), total=False, label="1", label_offset=(0, 1.2))
    connect((69.5, 11.5), (50.5, 13.5), total=True, arrow_to="p2", label="N", label_offset=(0, 1.2))

    # Address_Book 1:N Orders
    connect((53.0, 7.0), (56.5, 7.0), total=False, label="1", label_offset=(0, 1.3))
    connect((69.5, 9.5), (67.0, 7.4), total=True, arrow_to="p2", label="N", label_offset=(0.8, 1.2))

    # Orders 1:N Order_Detail (Weak Entity)
    connect((79.0, 13.6), (81.5, 15.3), total=True, label="1", label_offset=(-1.4, 0.6))
    connect((85.5, 21.4), (84.2, 19.6), total=True, arrow_to="p2", label="N", label_offset=(1.6, -0.3))

    # Dish 1:N Shopping_Cart & 1:N Order_Detail
    connect((50, 32.4), (50, 30.4), total=False, label="1", label_offset=(1.3, 0))
    connect((46, 23.6), (48, 25.8), total=False, arrow_to="p2", label="N", label_offset=(-1.5, 0.5))

    connect((56.5, 33.0), (63.5, 28.2), total=False, label="1", label_offset=(1.2, 0.9))
    connect((79.0, 24.5), (73.5, 26.8), total=False, arrow_to="p2", label="N", label_offset=(0, 1.3))

    # Legend box (placed cleanly in top-right free space)
    leg = FancyBboxPatch((69, 53.5), 29, 7.2, boxstyle="round,pad=0.35",
                         facecolor="#F8FAFC", edgecolor="#CBD5E1", linewidth=1.1, zorder=2)
    ax.add_patch(leg)
    ax.text(83.5, 59.3, "ER Notation (DSC5003 / RG Ch.2)", ha="center", va="center",
            fontsize=8.8, fontweight="bold", color="#1E293B")
    ax.text(83.5, 57.3, "Single Box = Strong Entity   |   Double Box = Weak Entity",
            ha="center", va="center", fontsize=7.6, color="#475569")
    ax.text(83.5, 55.4, "Double Line = Total Participation   |   Arrow (->) = Key Constraint",
            ha="center", va="center", fontsize=7.6, color="#475569")

    plt.tight_layout(pad=0.4)
    out_path = os.path.join(OUT_DIR, "er_conceptual_chen.png")
    plt.savefig(out_path, dpi=220)
    plt.close(fig)
    return out_path


def draw_logical_schema():
    """
    Render a clean 11+1 Table Physical/Logical Relational Schema Diagram
    showing all columns, PK/UK/FK badges, and Crow's Foot cardinalities.
    """
    fig, ax = plt.subplots(figsize=(20, 13.5), dpi=220)
    ax.set_xlim(0, 100)
    ax.set_ylim(0, 74)
    ax.axis("off")
    fig.patch.set_facecolor("#FFFFFF")

    ax.text(
        50, 71.8,
        "Logical & Physical Relational Schema — Online Food Delivery System (MySQL 8.0 InnoDB)",
        ha="center", va="center", fontsize=15.5, fontweight="bold", color="#0F172A"
    )
    ax.text(
        50, 69.7,
        "11 Core OLTP Tables + 1 Pre-Aggregated OLAP Table (daily_sales_summary) with Primary Keys, Foreign Keys & Cardinalities",
        ha="center", va="center", fontsize=10, color="#475569"
    )

    tables = {}

    def draw_table(name, x, y, w, cols, header_color="#1E3A8A", badge="OLTP"):
        row_h = 1.45
        head_h = 2.4
        total_h = head_h + len(cols) * row_h + 0.5
        # Shadow
        sh = FancyBboxPatch((x + 0.25, y - total_h - 0.25), w, total_h,
                            boxstyle="round,pad=0.1,rounding_size=0.35",
                            facecolor="#E2E8F0", edgecolor="none", zorder=1)
        ax.add_patch(sh)
        # Body
        body = FancyBboxPatch((x, y - total_h), w, total_h,
                              boxstyle="round,pad=0.1,rounding_size=0.35",
                              facecolor="#FFFFFF", edgecolor=header_color, linewidth=1.4, zorder=2)
        ax.add_patch(body)
        # Header
        hdr = FancyBboxPatch((x, y - head_h), w, head_h,
                             boxstyle="round,pad=0.1,rounding_size=0.35",
                             facecolor=header_color, edgecolor=header_color, linewidth=1.0, zorder=3)
        ax.add_patch(hdr)
        ax.text(x + 0.8, y - head_h / 2, name, ha="left", va="center",
                fontsize=9.5, fontweight="bold", color="#FFFFFF", zorder=4)
        ax.text(x + w - 0.7, y - head_h / 2, badge, ha="right", va="center",
                fontsize=7.0, fontweight="bold", color="#CBD5E1", zorder=4)

        for idx, (tag, col_name, col_type) in enumerate(cols):
            ry = y - head_h - 0.45 - idx * row_h - row_h / 2
            if tag == "PK":
                tc = "#B91C1C"
            elif tag == "FK":
                tc = "#0369A1"
            elif tag == "UK":
                tc = "#7C3AED"
            else:
                tc = "#64748B"
            if tag:
                ax.text(x + 0.6, ry, tag, ha="left", va="center",
                        fontsize=6.8, fontweight="bold", color=tc, zorder=4)
            ax.text(x + 3.2, ry, col_name, ha="left", va="center",
                    fontsize=7.4, fontweight=("bold" if tag in ("PK", "FK") else "normal"),
                    color="#0F172A", zorder=4)
            ax.text(x + w - 0.6, ry, col_type, ha="right", va="center",
                    fontsize=6.8, color="#64748B", zorder=4)

        tables[name] = {
            "x": x, "y": y, "w": w, "h": total_h,
            "left": (x, y - total_h / 2),
            "right": (x + w, y - total_h / 2),
            "top": (x + w / 2, y),
            "bottom": (x + w / 2, y - total_h),
        }

    # Row 1: Catalog & Staff (y top = 67)
    draw_table("employee", 2, 67, 20.5, [
        ("PK", "id", "BIGINT AI"),
        ("UK", "username", "VARCHAR(32)"),
        ("",   "name, password", "VARCHAR"),
        ("",   "phone, sex", "VARCHAR / TINYINT"),
        ("UK", "id_number", "VARCHAR(18)"),
        ("",   "status", "TINYINT(1)"),
        ("",   "create_time, update_time", "DATETIME"),
    ], header_color="#1E3A8A")

    draw_table("category", 26.5, 67, 20.5, [
        ("PK", "id", "BIGINT AI"),
        ("",   "type (1=Dish, 2=Setmeal)", "TINYINT"),
        ("UK", "name", "VARCHAR(32)"),
        ("",   "sort, status", "INT / TINYINT"),
        ("FK", "create_user", "BIGINT -> employee"),
        ("FK", "update_user", "BIGINT -> employee"),
    ], header_color="#1E3A8A")

    draw_table("dish", 51.5, 67, 21.5, [
        ("PK", "id", "BIGINT AI"),
        ("UK", "name", "VARCHAR(64)"),
        ("FK", "category_id", "BIGINT -> category"),
        ("",   "price", "DECIMAL(10,2)"),
        ("",   "stock (CHECK >= 0)", "INT"),
        ("",   "status, sort", "TINYINT / INT"),
        ("",   "image, description", "VARCHAR(255)"),
        ("FK", "create_user / update_user", "BIGINT -> employee"),
    ], header_color="#0F766E")

    draw_table("dish_flavor", 77, 67, 20.5, [
        ("PK", "id", "BIGINT AI"),
        ("FK", "dish_id", "BIGINT -> dish"),
        ("UK", "name (w/ dish_id)", "VARCHAR(32)"),
        ("",   "value", "VARCHAR(255)"),
    ], header_color="#9D174D", badge="WEAK")

    # Row 2: Setmeals & Pre-aggregation (y top = 46)
    draw_table("setmeal", 2, 46, 20.5, [
        ("PK", "id", "BIGINT AI"),
        ("FK", "category_id", "BIGINT -> category"),
        ("UK", "name", "VARCHAR(64)"),
        ("",   "price, stock", "DECIMAL / INT"),
        ("",   "status, image, desc", "TINYINT / VARCHAR"),
        ("FK", "create_user / update_user", "BIGINT -> employee"),
    ], header_color="#0F766E")

    draw_table("setmeal_dish", 26.5, 46, 21.0, [
        ("PK", "id", "BIGINT AI"),
        ("FK", "setmeal_id", "BIGINT -> setmeal"),
        ("FK", "dish_id", "BIGINT -> dish"),
        ("",   "name (snapshot)", "VARCHAR(64)"),
        ("",   "price (snapshot)", "DECIMAL(10,2)"),
        ("",   "copies", "INT"),
    ], header_color="#B45309", badge="M:N")

    draw_table("shopping_cart", 51.5, 46, 21.5, [
        ("PK", "id", "BIGINT AI"),
        ("FK", "user_id", "BIGINT -> user"),
        ("FK", "dish_id (XOR)", "BIGINT -> dish"),
        ("FK", "setmeal_id (XOR)", "BIGINT -> setmeal"),
        ("",   "name, image (snap)", "VARCHAR"),
        ("",   "dish_flavor, number", "VARCHAR / INT"),
        ("",   "amount", "DECIMAL(10,2)"),
    ], header_color="#9D174D", badge="WEAK")

    draw_table("daily_sales_summary", 77, 51, 20.5, [
        ("PK", "id", "BIGINT AI"),
        ("UK", "summary_date", "DATE"),
        ("FK", "category_id", "BIGINT -> category"),
        ("FK", "dish_id", "BIGINT -> dish"),
        ("",   "dish_name", "VARCHAR(64)"),
        ("",   "total_orders", "INT"),
        ("",   "total_quantity", "INT"),
        ("",   "total_revenue", "DECIMAL(12,2)"),
    ], header_color="#4338CA", badge="OLAP")

    # Row 3: Users, Addresses, Orders, Order Details (y top = 26.5)
    draw_table("user", 2, 26.5, 20.5, [
        ("PK", "id", "BIGINT AI"),
        ("UK", "openid", "VARCHAR(64)"),
        ("",   "name", "VARCHAR(32)"),
        ("",   "phone", "VARCHAR(16)"),
        ("",   "sex, id_number", "TINYINT / VARCHAR"),
        ("",   "avatar, create_time", "VARCHAR / DATETIME"),
    ], header_color="#1E3A8A")

    draw_table("address_book", 26.5, 26.5, 21.0, [
        ("PK", "id", "BIGINT AI"),
        ("FK", "user_id", "BIGINT -> user"),
        ("",   "consignee, sex, phone", "VARCHAR / TINYINT"),
        ("",   "province_code / name", "VARCHAR"),
        ("",   "city_code / name", "VARCHAR"),
        ("",   "district_code / name", "VARCHAR"),
        ("",   "detail, label, is_default", "VARCHAR / TINYINT"),
    ], header_color="#9D174D", badge="WEAK")

    draw_table("orders", 51.5, 27.5, 21.5, [
        ("PK", "id", "BIGINT AI"),
        ("UK", "number", "VARCHAR(50)"),
        ("FK", "user_id", "BIGINT -> user"),
        ("FK", "address_book_id", "BIGINT -> address_book"),
        ("",   "status, pay_method, pay_status", "TINYINT"),
        ("",   "amount, pack_amount", "DECIMAL(10,2)"),
        ("",   "order_time, checkout_time", "DATETIME"),
        ("",   "phone, address, consignee", "SNAPSHOT"),
        ("",   "delivery_status, delivery_time", "TINYINT / DATETIME"),
    ], header_color="#0F766E")

    draw_table("order_detail", 77, 27.5, 20.5, [
        ("PK", "id", "BIGINT AI"),
        ("FK", "order_id", "BIGINT -> orders"),
        ("FK", "dish_id (XOR)", "BIGINT -> dish"),
        ("FK", "setmeal_id (XOR)", "BIGINT -> setmeal"),
        ("",   "name, image (snap)", "VARCHAR"),
        ("",   "dish_flavor", "VARCHAR(64)"),
        ("",   "number", "INT"),
        ("",   "amount (unit snap)", "DECIMAL(10,2)"),
    ], header_color="#9D174D", badge="WEAK")

    def link(t1, s1, t2, s2, card="1:N", color="#475569", ls="-", rad=0.0, label_pos=0.5):
        p1 = tables[t1][s1]
        p2 = tables[t2][s2]
        ax.annotate(
            "", xy=p2, xytext=p1,
            arrowprops=dict(arrowstyle="-|>,head_width=0.35,head_length=0.55",
                            color=color, lw=1.4, linestyle=ls,
                            connectionstyle=f"arc3,rad={rad}"),
            zorder=1
        )
        mx = p1[0] + (p2[0] - p1[0]) * label_pos
        my = p1[1] + (p2[1] - p1[1]) * label_pos
        ax.text(mx, my, card, ha="center", va="center", fontsize=7.2, fontweight="bold",
                color=color, bbox=dict(boxstyle="round,pad=0.12", facecolor="white", edgecolor="none", alpha=0.9),
                zorder=5)

    def link_pts(pts, card="1:N", color="#475569", ls="-", label_xy=None):
        xs = [p[0] for p in pts]
        ys = [p[1] for p in pts]
        ax.plot(xs[:-1], ys[:-1], color=color, lw=1.4, linestyle=ls, zorder=1)
        ax.annotate(
            "", xy=pts[-1], xytext=pts[-2],
            arrowprops=dict(arrowstyle="-|>,head_width=0.35,head_length=0.55",
                            color=color, lw=1.4, linestyle=ls),
            zorder=1
        )
        if label_xy:
            ax.text(label_xy[0], label_xy[1], card, ha="center", va="center",
                    fontsize=7.2, fontweight="bold", color=color,
                    bbox=dict(boxstyle="round,pad=0.12", facecolor="white", edgecolor="none", alpha=0.92),
                    zorder=5)

    # Clean non-crossing relationships
    link("employee", "right", "category", "left", "1:N", "#334155")
    link("category", "right", "dish", "left", "1:N", "#334155")
    link("dish", "right", "dish_flavor", "left", "1:N", "#9D174D")
    link_pts([(36.5, 54.0), (36.5, 50.0), (12.0, 50.0), (12.0, 46.0)],
             card="1:N", color="#334155", label_xy=(24.0, 50.0))
    link("setmeal", "right", "setmeal_dish", "left", "1:N", "#B45309")
    link_pts([(56.0, 51.5), (56.0, 49.0), (37.0, 49.0), (37.0, 46.0)],
             card="1:N", color="#B45309", label_xy=(46.5, 49.0))

    link("user", "right", "address_book", "left", "1:N", "#9D174D")
    # user -> shopping_cart routed through corridor y=30
    link_pts([(12.0, 26.5), (12.0, 29.8), (54.0, 29.8), (54.0, 32.0)],
             card="1:N", color="#9D174D", label_xy=(33.0, 29.8))
    # dish -> shopping_cart
    link("dish", "bottom", "shopping_cart", "top", "1:N", "#0F766E")
    # setmeal -> shopping_cart routed cleanly at y=33.5
    link_pts([(12.0, 33.2), (12.0, 31.2), (62.0, 31.2), (62.0, 32.0)],
             card="1:N", color="#0F766E", label_xy=(37.0, 31.2))

    # user -> orders routed below row 3
    link_pts([(12.0, 13.8), (12.0, 9.2), (62.0, 9.2), (62.0, 10.8)],
             card="1:N", color="#0F766E", label_xy=(37.0, 9.2))
    link("address_book", "right", "orders", "left", "1:N", "#0F766E")
    link("orders", "right", "order_detail", "left", "1:N", "#9D174D")
    # dish -> order_detail routed in the open vertical corridor x=75.0
    link_pts([(73.0, 54.0), (75.0, 54.0), (75.0, 29.2), (87.0, 29.2), (87.0, 27.5)],
             card="1:N", color="#0F766E", ls="--", label_xy=(75.0, 41.5))
    # dish -> daily_sales_summary
    link_pts([(73.0, 58.0), (75.0, 58.0), (75.0, 44.0), (77.0, 44.0)],
             card="1:N", color="#4338CA", ls="--", label_xy=(75.0, 51.0))

    # Legend footer
    ax.text(
        50, 2.2,
        "Legend:   PK = Primary Key (Clustered InnoDB B+ Tree)   |   UK = Unique Candidate Key   |   FK = Foreign Key   |   "
        "Solid Line = OLTP Referential Integrity   |   Dashed Line = Analytical / Snapshot Reference",
        ha="center", va="center", fontsize=8.5, color="#334155",
        bbox=dict(boxstyle="round,pad=0.4", facecolor="#F8FAFC", edgecolor="#CBD5E1")
    )

    plt.tight_layout(pad=0.4)
    out_path = os.path.join(OUT_DIR, "er_logical_schema.png")
    plt.savefig(out_path, dpi=220)
    plt.close(fig)
    return out_path


if __name__ == "__main__":
    p1 = draw_chen_er()
    p2 = draw_logical_schema()
    print("Generated:", p1)
    print("Generated:", p2)
