import { useEffect, useState } from "react";
import { Link, Navigate } from "react-router-dom";
import { isAxiosError } from "axios";
import { Header } from "@/components/layout/Header";
import { Footer } from "@/components/layout/Footer";
import { formatVND } from "@/lib/formatters";
import { codService, type CodOrder } from "@/services/codService";
import { useAuthStore } from "@/store/useAuthStore";

const button = "rounded-lg border px-4 py-2 disabled:opacity-50";
const message = (err: unknown) => isAxiosError(err) && typeof err.response?.data?.message === "string"
  ? err.response.data.message : "Chưa thể đối soát. Hãy tải lại danh sách để kiểm tra.";

export function DashboardPage() {
  const { user, refreshToken } = useAuthStore();
  if (user?.role === "ROLE_SELLER") return <Navigate to="/seller/shop" replace />;
  if (user?.role !== "ROLE_ADMIN") return <Navigate to="/orders" replace />;
  return <div className="min-h-screen flex flex-col bg-slate-50"><Header />
    <main className="w-full max-w-5xl mx-auto px-4 py-8 flex-1 space-y-5">
      <Link to="/admin/users" className="text-sky-700">Quản lý tài khoản</Link>
      <h1 className="text-2xl font-bold">Đối soát COD</h1>
      <p>Chỉ xác nhận khi đã nhận đủ tiền. Mỗi đơn đã giao cần một mã chứng từ riêng.</p>
      <SettlementList key={refreshToken} />
    </main><Footer /></div>;
}

function SettlementList() {
  const [page, setPage] = useState(1);
  const [rows, setRows] = useState<CodOrder[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [revision, setRevision] = useState(0);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  useEffect(() => {
    let active = true;
    setLoading(true); setError(""); setRows([]);
    codService.outstanding(page)
      .then(data => { if (active) setRows(data); })
      .catch(err => { if (active) setError(message(err)); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [page, revision]);

  async function settle(row: CodOrder, form: FormData) {
    if (loading || saving) return;
    setError(""); setSuccess("");
    const amount = Number(form.get("amount"));
    if (amount !== Number(row.amount)) { setError("Số tiền thực nhận chưa khớp với đơn hàng."); return; }
    if (!window.confirm(`Xác nhận đã nhận ${formatVND(amount)} cho đơn ${row.orderCode}?`)) return;
    setSaving(true);
    try {
      const result = await codService.confirm(row.orderCode, String(form.get("reference")).trim(), amount);
      if (!result.settled) throw new Error();
      setSuccess(`Đã đối soát đơn ${row.orderCode}.`);
      setRevision(value => value + 1);
    } catch (err) { setError(message(err)); }
    finally { setSaving(false); }
  }

  return <section className="space-y-4">
    {error && <p role="alert" className="text-red-700">{error}</p>}
    {success && <p role="status" className="text-emerald-700 break-all">{success}</p>}
    {loading ? <p role="status">Đang tải…</p> : !rows.length && !error && <p>Trang này không có đơn chờ đối soát.</p>}
    {rows.map(row => <form key={row.orderCode} className="rounded-xl border bg-white p-5 space-y-4"
      onSubmit={event => { event.preventDefault(); void settle(row, new FormData(event.currentTarget)); }}>
      <div className="flex flex-wrap justify-between gap-3">
        <div><h2 className="font-semibold">{row.shopName || "Đơn COD"}</h2><p className="text-sm break-all">{row.orderCode}</p></div>
        <strong>{formatVND(Number(row.amount))}</strong>
      </div>
      <fieldset disabled={saving || loading} className="flex flex-wrap items-end gap-4 text-sm">
        <label>Mã chứng từ<input name="reference" className="block border rounded-lg p-2" required
          minLength={3} maxLength={80} pattern="[A-Za-z0-9._\/\-]+" /></label>
        <label>Thực nhận (đ)<input name="amount" type="number" min="0.01" step="0.01" required className="block border rounded-lg p-2" /></label>
        <button className={button + " bg-sky-600 text-white"}>Xác nhận đã thu</button>
      </fieldset>
    </form>)}
    <div className="flex flex-wrap gap-3 items-center text-sm">
      <button className={button} disabled={loading || saving} onClick={() => setRevision(value => value + 1)}>Tải lại</button>
      <button className={button} disabled={page === 1 || loading || saving} onClick={() => setPage(page - 1)}>Trang trước</button>
      <span>Trang {page}</span>
      <button className={button} disabled={rows.length < 20 || loading || saving} onClick={() => setPage(page + 1)}>Trang sau</button>
    </div>
  </section>;
}
