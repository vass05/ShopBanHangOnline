import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { isAxiosError } from "axios";
import { ArrowUpRight, Boxes, CalendarDays, CircleCheck, RefreshCw, ShoppingBag, Wallet } from "lucide-react";
import { loadDashboard, type DailySales, type Period, type SalesDashboard } from "@/services/dashboardService";
import { formatVND } from "@/lib/formatters";

const panel = "rounded-2xl bg-white border border-slate-200 p-5 shadow-sm min-w-0";
const date = (iso: string) => iso.split("-").reverse().join("/");
const short = (iso: string) => date(iso).slice(0,5);
const statuses: Record<string, string> = {
  PENDING: "Chờ xác nhận", CONFIRMED: "Đã xác nhận", PROCESSING: "Đang đóng gói", SHIPPING: "Đang giao",
  DELIVERED: "Đã giao", CANCELLED: "Đã hủy", RETURNED: "Đã trả hàng",
};

function Trend({days}: {days: DailySales[]}) {
  const [metric, setMetric] = useState<"paidAmount" | "orders">("paidAmount");
  const [index, setIndex] = useState(days.length - 1);
  const peak = Math.max(1, ...days.map(d => d[metric]));
  const selected = days[index] || days[days.length - 1];
  const text = (d: DailySales) => metric === "paidAmount" ? formatVND(d.paidAmount) : d.orders + " đơn";
  return <section className={panel}>
    <div className="flex flex-wrap justify-between items-center gap-3">
      <h2 className="font-bold text-lg">Theo ngày tạo đơn</h2>
      <div className="flex text-xs p-1 bg-slate-100 rounded-lg">
        {(["paidAmount", "orders"] as const).map(m => <button key={m} aria-pressed={m === metric} onClick={() => setMetric(m)}
          className={`rounded-md py-2 px-3 font-semibold ${m === metric ? "bg-white text-sky-700 shadow-sm" : "text-slate-600"}`}>
          {m === "paidAmount" ? "Đã thanh toán" : "Số đơn"}</button>)}
      </div>
    </div>
    <p className="mt-5 text-sm text-slate-600">{date(selected.date)} <strong className="ml-2 text-sky-800">{text(selected)}</strong></p>
    <div className="relative mt-4 h-44">
      <div aria-hidden="true" className="absolute inset-0 flex flex-col justify-between">{[1,2,3,4,5].map(n => <div key={n} className="border-t border-dashed border-slate-200" />)}</div>
      <div className="absolute inset-0 flex">
        {days.map((d,i) => <button key={d.date} aria-label={date(d.date) + " · " + text(d)} title={date(d.date) + " · " + text(d)}
          aria-pressed={d.date === selected.date} onFocus={() => setIndex(i)} onMouseEnter={() => setIndex(i)} onClick={() => setIndex(i)}
          className="flex-1 flex justify-center items-end min-w-0 rounded-md hover:bg-sky-50 focus-visible:outline-sky-700">
          <span className={`w-3/4 max-w-10 rounded-t-md ${d.date === selected.date ? "bg-sky-700" : "bg-cyan-400"}`}
            style={{height:d[metric] ? Math.max(1,d[metric] * 100 / peak) + "%" : "2px", opacity:d[metric] ? 1 : 0.3}} />
        </button>)}
      </div>
      {!days.some(d => d[metric]) && <span className="absolute inset-0 flex items-center justify-center text-slate-500 text-sm pointer-events-none">Chưa có dữ liệu trong kỳ</span>}
    </div>
    <div className="flex justify-between mt-2 text-xs text-slate-500">
      {[0, 1, 2, 3].map(n => <span key={n}>{short(days[Math.round(n * (days.length - 1) / 3)].date)}</span>)}
    </div>
    <details className="mt-4 text-sm"><summary className="text-sky-700 cursor-pointer">Xem bảng từng ngày</summary>
      <div className="max-h-60 overflow-y-auto"><table className="w-full text-right mt-2">
        <thead><tr><th className="text-left">Ngày</th><th>Đơn</th><th>Đã thanh toán</th></tr></thead>
        <tbody>{days.map(d => <tr key={d.date} className="border-t"><td className="py-2 text-left">{date(d.date)}</td><td>{d.orders}</td><td>{formatVND(d.paidAmount)}</td></tr>)}</tbody>
      </table></div>
    </details>
  </section>;
}

function Overview({report: r, admin}: {report: SalesDashboard; admin: boolean}) {
  const ops = r.operations;
  const tasks = [
    {title:"Chờ xác nhận", count:ops.pending, path:admin ? "" : "/seller/orders?status=PENDING"},
    {title:"SKU còn ≤ 5", count:ops.lowStock, path:admin ? "" : "/seller/products?inventory=low-stock"},
    {title:"Đơn đã thu tiền bị hủy hoặc trả", count:ops.closedPaid, path:""},
    {title:"COD chờ đối soát", count:ops.awaitingCod, path:admin ? "#cod" : "/seller/orders?status=DELIVERED&paymentStatus=UNPAID"},
  ];
  return <>
    <div className="flex flex-wrap gap-3 items-center justify-between text-sm text-slate-600">
      <strong className="break-all">{admin ? "Toàn sàn HeliShop" : r.shopName}</strong>
      <span className="flex items-center gap-2"><CalendarDays size={16} />{date(r.fromDate)} – {date(r.toDate)} · GMT+7</span>
    </div>
    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
      <section className="rounded-2xl p-5 bg-gradient-to-br from-sky-800 to-sky-600 text-white shadow-sm">
        <div className="flex items-center gap-2 text-sm"><Wallet size={18}/>Tiền đã thanh toán</div>
        <p className="text-2xl mt-4 font-bold break-words" data-testid="paid-total">{formatVND(r.paidAmount)}</p>
      </section>
      {[
        {label:"Đơn trong kỳ", amount:r.orders, Icon: ShoppingBag},
        {label:"Đơn đã thanh toán", amount:r.paidOrders, Icon: CircleCheck},
        {label:"Sản phẩm đang bật", amount:ops.activeProducts, Icon: Boxes},
      ].map(({label, amount, Icon}) => <section key={label} className={panel}>
        <div className="flex items-center gap-2 text-sm text-slate-600"><Icon className="text-sky-700" size={18}/>{label}</div>
        <p className="text-2xl mt-4 font-bold">{amount.toLocaleString("vi-VN")}</p>
      </section>)}
    </div>
    <p className="text-xs text-slate-600">Tổng tiền của đơn đã thanh toán gồm phí giao hàng, đã trừ ưu đãi và loại đơn hủy hoặc trả. Khoản này chưa trừ phí sàn.</p>
    <div className="grid gap-5 lg:grid-cols-[1.65fr_1fr]">
      <Trend days={r.daily} />
      <section className={panel}><h2 className="font-bold text-lg">Trạng thái đơn trong kỳ</h2>
        <div className="space-y-3 mt-5">{Object.entries(statuses).map(([key, label]) => <div key={key}>
          <div className="flex justify-between text-sm mb-1"><span>{label}</span><strong>{r.statuses[key] || 0}</strong></div>
          <div className="rounded-full bg-slate-100 h-1.5 overflow-hidden">
            <div className={`h-full ${key === "DELIVERED" ? "bg-emerald-500" : ["CANCELLED","RETURNED"].includes(key) ? "bg-rose-400" : "bg-sky-500"}`} style={{width:(r.statuses[key] || 0) * 100 / Math.max(1,r.orders) + "%"}} />
          </div>
        </div>)}</div>
      </section>
    </div>
    <div className="grid gap-5 lg:grid-cols-2">
      <section className={panel}>
        <h2 className="font-bold text-lg">Sản phẩm bán chạy</h2>
        <p className="text-xs text-slate-500 mt-1 mb-4">Theo số lượng trong đơn đã thanh toán của kỳ</p>
        {!r.topProducts.length && <p className="text-slate-500 py-6 text-sm">Chưa có sản phẩm đã thanh toán.</p>}
        {r.topProducts.map((item,i) => <div key={item.id} className="flex items-center gap-3 text-sm py-3 border-t">
          <span className="w-7 h-7 rounded-lg bg-sky-50 text-sky-800 font-bold grid place-items-center shrink-0">{i+1}</span>
          <div className="flex-1 min-w-0 break-words">
            {admin ? <><p>{item.name}</p><p className="text-xs text-slate-500">{item.shopName}</p></> :
              <Link className="hover:underline text-sky-800" to={`/seller/products?product=${item.id}`}>{item.name}</Link>}
          </div>
          <strong>{item.quantity}</strong>
        </div>)}
      </section>
      <section className={panel}>
        <h2 className="font-bold text-lg">Cần xử lý hiện tại</h2>
        <p className="text-xs text-slate-500 mt-1 mb-4">Bao gồm cả những đơn tạo trước kỳ đã chọn</p>
        {tasks.map(({title,count,path}) => {
          const content = <><span className="flex items-center gap-2">{title}{path && <ArrowUpRight size={14}/>}</span><strong>{count}</strong></>;
          const cls = "flex items-center justify-between text-sm py-3 border-t";
          return path === "#cod" ? <a key={title} className={cls+" text-sky-800 hover:underline"} href={path}>{content}</a> : path ? <Link key={title} className={cls+" text-sky-800 hover:underline"} to={path}>{content}</Link> : <div key={title} className={cls}>{content}</div>;
        })}
        {!admin && ops.closedPaid > 0 && <div className="flex flex-wrap gap-4 mb-3 text-sm text-sky-800 underline">
          <Link to="/seller/orders?status=CANCELLED&paymentStatus=PAID">Đã thu tiền và hủy</Link>
          <Link to="/seller/orders?status=RETURNED&paymentStatus=PAID">Đã thu tiền và trả hàng</Link>
        </div>}
        <p className="px-3 py-2 text-amber-900 bg-amber-50 rounded-lg text-sm">COD chưa đối soát · <strong>{formatVND(ops.codAmount)}</strong></p>
      </section>
    </div>
    {admin && r.platform && <section className={panel}><h2 className="font-bold text-lg">Quy mô sàn hiện tại</h2>
      <div className="grid grid-cols-3 gap-3 mt-4 text-sm">
        {[["Người mua",r.platform.buyers],["Người bán",r.platform.sellers],["Gian hàng",r.platform.shops]].map(([label,n]) =>
          <p key={label}>{label}<strong className="block text-xl mt-1">{n.toLocaleString("vi-VN")}</strong></p>)}
      </div>
    </section>}
  </>;
}

export function SalesReport({admin, revision}: {admin: boolean; revision: number}) {
  const [days, setDays] = useState<Period>(7);
  const [data, setData] = useState<SalesDashboard>();
  const [error, setError] = useState("");
  const [retry, setRetry] = useState(0);
  useEffect(() => {
    let active = true;
    setError(""); setData(undefined);
    loadDashboard(days).then(result => { if (active) setData(result); })
      .catch(err => { if (active) setError(isAxiosError(err) && err.response?.data?.message || "Chưa tải được báo cáo."); });
    return () => { active = false; };
  }, [days, revision, retry]);
  return <>
    <div className="flex flex-wrap gap-4 justify-between items-center">
      <h1 className="text-2xl font-bold">{admin ? "Tổng quan toàn sàn" : "Tổng quan bán hàng"}</h1>
      <div className="flex gap-1 bg-white rounded-xl border p-1">
        {([7,30,90] as const).map(n => <button key={n} onClick={() => setDays(n)} aria-pressed={n===days}
          className={`text-sm px-3 py-2 rounded-lg ${n===days ? "bg-sky-700 text-white" : "text-slate-600 hover:bg-slate-50"}`}>{n} ngày</button>)}
        <button aria-label="Tải lại báo cáo" className="px-2 text-sky-700" onClick={() => setRetry(n => n+1)}><RefreshCw size={17}/></button>
      </div>
    </div>
    {error ? <p role="alert" className="rounded-xl bg-red-50 p-4 text-red-700">{error} <button className="underline" onClick={() => setRetry(n => n+1)}>Thử lại</button></p>
      : data ? <Overview key={data.fromDate} report={data} admin={admin}/> : <p role="status">Đang tải báo cáo…</p>}
  </>;
}
