import { api, sessionRequestConfig } from "@/lib/api";

export interface ShopDto {
  id: number;
  ownerId: number;
  revision: number;
  pickupAddress?: string;
  returnAddress?: string;
  paused: boolean;
  shopName: string;
  description?: string;
  logoUrl?: string;
  bannerUrl?: string;
  status: "ACTIVE" | "INACTIVE" | "BANNED";
  createdAt: string;
}

export interface OpenShopPayload { shopName: string; description?: string }

export type PublicShop = Pick<ShopDto, "id" | "shopName" | "description" | "logoUrl" | "bannerUrl" | "paused">;
export const shopService = {
  async storefront(id: number): Promise<PublicShop> {
    return (await api.get(`/storefronts/${id}`)).data.data;
  },
  async update({ shopName, description, logoUrl, bannerUrl, pickupAddress, returnAddress, paused, revision }: ShopDto): Promise<ShopDto> {
    return (await api.put("/shops/me", { shopName, description, logoUrl, bannerUrl, pickupAddress, returnAddress, paused, revision }, sessionRequestConfig())).data.data;
  },
  async upload(file: File): Promise<string> {
    const data = new FormData();
    data.append("file", file);
    return (await api.post("/shops/me/images", data, { ...sessionRequestConfig(), headers: { "Content-Type": "multipart/form-data" } })).data.data;
  },
  async mine(): Promise<ShopDto | null> {
    return (await api.get("/shops/me", sessionRequestConfig())).data.data ?? null;
  },
  async open({ shopName, description }: OpenShopPayload): Promise<ShopDto> {
    return (await api.post("/shops/me", { shopName, description }, sessionRequestConfig())).data.data;
  },
};
