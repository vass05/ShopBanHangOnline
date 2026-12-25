import { api, sessionRequestConfig } from "@/lib/api";

export type Period = 7 | 30 | 90;
export interface DailySales { date: string; orders: number; paidAmount: number }
export interface SalesDashboard {
  shopName?: string;
  fromDate: string; toDate: string;
  orders: number; paidOrders: number; paidAmount: number; statuses: Record<string,number>;
  daily: DailySales[];
  topProducts: { id: number; name: string; shopName: string; quantity: number }[];
  operations: { pending: number; awaitingCod: number; codAmount: number; closedPaid: number; lowStock: number; activeProducts: number };
  platform?: { buyers: number; sellers: number; shops: number };
}

export async function loadDashboard(days: Period): Promise<SalesDashboard> {
  return (await api.get("/dashboard", { ...sessionRequestConfig(), params: { days } })).data.data;
}
