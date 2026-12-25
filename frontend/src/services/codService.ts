import { api, sessionRequestConfig } from "@/lib/api";

export interface CodOrder { orderCode: string; shopName?: string; amount: number; settled: boolean }
export const codService = {
  async outstanding(page: number): Promise<CodOrder[]> {
    return (await api.get("/admin/cod", { ...sessionRequestConfig(), params: { page } })).data.data;
  },
  async confirm(code: string, reference: string, amount: number): Promise<CodOrder> {
    return (await api.post(`/admin/cod/${encodeURIComponent(code)}`, { reference, amount }, sessionRequestConfig())).data.data;
  },
};
