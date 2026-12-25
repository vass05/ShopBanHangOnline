import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { sellerProductService, type InventoryPage } from "@/services/sellerProductService";

const reasons: Record<string,string> = { INITIAL:"Nhập ban đầu", ADJUST:"Điều chỉnh", ORDER:"Đặt hàng", CANCELLED:"Hủy đơn", RETURNED:"Trả hàng" };

export function Inventory() {
  const [params, setParams] = useSearchParams();
  const low = params.get("inventory") === "low-stock";
  const page = Number(params.get("page")) || 1;
  const [data, setData] = useState<InventoryPage>();
  const [error, setError] = useState(false);
  const [retry, setRetry] = useState(0);
  useEffect(() => {
    let active = true;
    setData(undefined); setError(false);
    sellerProductService.inventory(low ? "low-stock" : "inventory", page)
      .then(result => { if (active) setData(result); })
      .catch(() => { if (active) setError(true); });
    return () => { active = false; };
  }, [low, page, retry]);
  function go(next: number) {
    setParams({inventory: low ? "low-stock" : "inventory", page: String(next)});
  }
  return <section className="bg-white border rounded-xl p-5 space-y-4">
    <h2 className="font-bold text-lg">{low ? "SKU còn tối đa 5 sản phẩm" : "Lịch sử nhập và xuất kho"}</h2>
    {error ? <p role="alert">Chưa tải được dữ liệu. <button className="underline" onClick={() => setRetry(v => v+1)}>Thử lại</button></p>
      : !data ? <p role="status">Đang tải…</p> : !data.items.length ? <p>Chưa có dữ liệu.</p> : <>
      {data.items.map(item => <div key={item.id} className="flex items-center justify-between gap-4 border-t py-3 text-sm">
        <div className="min-w-0 break-all"><Link className="font-semibold text-sky-700 hover:underline" to={`/seller/products?product=${item.productId}`}>{item.skuCode}</Link>
          <p>{item.productName || reasons[item.reason || ""]} {item.orderCode}</p>
          {item.createdAt && <p className="text-slate-500">{new Date(item.createdAt).toLocaleString("vi-VN")}</p>}</div>
        {low ? <strong className="text-amber-700 shrink-0">Còn {item.stockQuantity}</strong> :
          <div className="shrink-0 text-right"><strong className={Number(item.delta)>0 ? "text-emerald-700" : "text-red-700"}>{Number(item.delta)>0 ? "+" : ""}{item.delta}</strong><p>Tồn {item.balance}</p></div>}
      </div>)}
      <div className="flex gap-4 justify-end text-sm">
        <button disabled={page === 1} className="disabled:opacity-40" onClick={() => go(page-1)}>Trước</button>
        <span>{page} / {data.totalPages}</span>
        <button disabled={page >= data.totalPages} className="disabled:opacity-40" onClick={() => go(page+1)}>Sau</button>
      </div>
    </>}
  </section>;
}
