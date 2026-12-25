import { useState } from "react";
import { isAxiosError } from "axios";
import { Upload, X } from "lucide-react";
import { shopService } from "@/services/shopService";
import { mediaUrl } from "@/lib/mediaUrl";

interface Props {
  label: string; urls: string[]; limit?: number;
  onChange: (urls: string[]) => void; onBusy: (busy: boolean) => void;
}

export function SellerImage({label, urls, limit = 1, onChange, onBusy}: Props) {
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  async function upload(files: File[]) {
    if (!files.length || busy) return;
    setError("");
    const next = limit === 1 ? [] : [...urls];
    if (files.length + next.length > limit) return setError(`Chỉ chọn tối đa ${limit} ảnh.`);
    if (files.some(file => !["image/png", "image/jpeg"].includes(file.type) || file.size > 5242880)) {
      return setError("Chọn JPEG hoặc PNG tối đa 5 MB mỗi ảnh.");
    }
    setBusy(true); onBusy(true);
    try {
      for (const file of files) next.push(await shopService.upload(file));
      onChange(next);
    } catch (err) {
      setError(isAxiosError(err) && err.response?.data?.message || "Chưa tải được ảnh. Hãy thử lại.");
    } finally { setBusy(false); onBusy(false); }
  }
  return <div className="space-y-2">
    <div className="flex flex-wrap gap-3 items-center">
      {urls.map((url, index) => <div className="relative" key={index}>
        <img src={mediaUrl(url)} alt={label} className="w-20 h-20 rounded-xl border object-cover" />
        <button type="button" aria-label={`Bỏ ${label} ${index + 1}`} onClick={() => onChange(urls.filter((_, i) => i !== index))}
          className="absolute -right-1 -top-1 rounded-full bg-slate-800 text-white p-1"><X size={14}/></button>
      </div>)}
      {(limit === 1 || urls.length < limit) && <label className="inline-flex gap-2 items-center cursor-pointer rounded-lg border border-dashed border-sky-400 bg-sky-50 text-sky-800 text-sm px-3 py-2 focus-within:ring-2">
        <Upload size={16}/>{busy ? "Đang tải…" : label}
        <input type="file" className="sr-only" aria-label={label} accept="image/png,image/jpeg" multiple={limit > 1} disabled={busy}
          onChange={e => { void upload(Array.from(e.target.files || [])); e.target.value = ""; }} />
      </label>}
    </div>
    <p className="text-xs text-slate-500">PNG, JPEG · Tối đa 5 MB{limit > 1 && ` · ${urls.length}/${limit} ảnh`}</p>
    {error && <p role="alert" className="text-sm text-red-700">{error}</p>}
  </div>;
}
