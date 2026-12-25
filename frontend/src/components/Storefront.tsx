import { useEffect, useState } from "react";
import { shopService, type PublicShop } from "@/services/shopService";
import { mediaUrl } from "@/lib/mediaUrl";
import { Store } from "lucide-react";

export function Storefront({id}: {id: number}) {
  const [shop, setShop] = useState<PublicShop>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    let active = true;
    shopService.storefront(id).then(value => { if (active) setShop(value); })
      .catch(() => { if (active) setFailed(true); });
    return () => { active = false; };
  }, [id]);
  if (failed) return <p role="alert">Không thể tải thông tin gian hàng.</p>;
  if (!shop) return <p role="status">Đang tải gian hàng…</p>;
  return <section className="rounded-2xl bg-white border overflow-hidden">
    <div className="h-36 sm:h-52 bg-gradient-to-r from-sky-800 to-cyan-500">
      {shop.bannerUrl && <img src={mediaUrl(shop.bannerUrl)} className="w-full h-full object-cover" alt="Ảnh bìa cửa hàng" />}
    </div>
    <div className="px-6 pb-6">
      <div className="-mt-11 bg-sky-100 text-sky-800 border-4 border-white w-24 h-24 rounded-2xl overflow-hidden grid place-items-center">
        {shop.logoUrl ? <img src={mediaUrl(shop.logoUrl)} className="w-full h-full object-cover" alt="Logo" /> : <Store size={36}/>}
      </div>
      <h1 className="text-2xl font-bold mt-3 break-words">{shop.shopName}</h1>
      {shop.paused && <p className="text-amber-800 mt-2">Gian hàng đang tạm nghỉ, chưa nhận đơn mới.</p>}
      <p className="text-slate-600 mt-2 whitespace-pre-wrap break-words">{shop.description}</p>
    </div>
  </section>;
}
