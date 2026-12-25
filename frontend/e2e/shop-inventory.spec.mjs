import { test, expect } from '@playwright/test';
import { randomUUID } from 'node:crypto';
import { register, login, data, authorization, addAddress, checkout } from './helpers.mjs';

test('seller uploads photos, pauses the shop, manages a SKU and sees its real inventory history', async ({page, request}) => {
  const seller = await register(request, 'shop-settings', 'ROLE_SELLER');
  const headers = authorization(seller);
  const shop = await data(await request.post('/api/v1/shops/me',{headers,data:{shopName:randomUUID()}}),201);
  const buyer = await register(request, 'shop-visitor');
  const address = await addAddress(request,buyer);
  const categories = await data(await request.get('/api/v1/categories/tree'));
  const code = 'A-' + randomUUID();
  const product = await data(await request.post('/api/v1/seller/products',{headers,data:{
    product: {name:'Sản phẩm thử', categoryId:categories[0].id, status:'ACTIVE'},
    skus:[{skuCode:code,price:100000,stockQuantity:5,attributes:{}}]
  }}),201);
  const sku = product.skus[0];
  const items = [{skuId:sku.id,quantity:1}];
  const quote = () => request.post('/api/v1/orders/quote',{headers:authorization(buyer),data:{addressId:address.id,paymentMethod:'COD',items}});
  await login(page,seller);
  const png = Buffer.from(await page.evaluate(() => {
    const canvas = document.createElement('canvas');
    canvas.width = canvas.height = 12;
    canvas.getContext('2d').fillRect(0,0,12,12);
    return canvas.toDataURL().split(',')[1];
  }), 'base64');
  async function upload(label) {
    const result = page.waitForResponse(r=>r.url().endsWith('/shops/me/images'));
    await page.getByLabel(label,{exact:true}).setInputFiles({name:'sample.png',mimeType:'image/png',buffer:png});
    const url = await data(await result);
    expect(url).toMatch(/^\/uploads\/shops\//);
    await expect(page.getByAltText(label,{exact:true})).toHaveAttribute('src',url);
    expect((await request.get(url)).ok()).toBeTruthy();
  }
  const name = 'Shop ' + randomUUID();
  await page.getByRole('button',{name:'Chỉnh sửa gian hàng'}).click();
  await page.getByLabel('Tên gian hàng',{exact:true}).fill(name);
  await page.getByLabel('Địa chỉ lấy hàng').fill('Địa chỉ riêng');
  await upload('Tải logo');
  await upload('Tải ảnh bìa');
  await page.getByLabel(/Tạm nghỉ bán/).check();
  await page.getByRole('button',{name:'Lưu gian hàng'}).click();
  await expect(page.getByRole('heading',{name,exact:true})).toBeVisible();
  expect((await quote()).status()).toBe(400);
  const publicShop = await data(await request.get('/api/v1/storefronts/'+shop.id));
  expect(publicShop.pickupAddress).toBeUndefined();
  await page.getByRole('link',{name:/Xem trang công khai/}).click();
  await expect(page.getByRole('heading',{name,exact:true})).toBeVisible();
  await expect(page.getByText(/Gian hàng đang tạm nghỉ/)).toBeVisible();
  await page.goto('/seller/shop');
  await page.getByRole('button',{name:'Chỉnh sửa gian hàng'}).click();
  await expect(page.getByLabel('Địa chỉ lấy hàng')).toHaveValue('Địa chỉ riêng');
  await page.getByLabel(/Tạm nghỉ bán/).uncheck();
  await page.getByRole('button',{name:'Lưu gian hàng'}).click();
  await expect(page.getByRole('button',{name:'Chỉnh sửa gian hàng'})).toBeVisible();
  await page.goto('/seller/products?product='+product.id);
  await upload('Tải ảnh chính');
  await upload('Thêm ảnh vào album');
  await page.getByRole('button',{name:'Lưu thông tin'}).click();
  await expect(page.getByRole('status')).toContainText('Đã lưu');
  await page.goto('/product/'+product.id);
  await expect(page.getByAltText('thumb')).toHaveCount(2);
  const {orders} = await checkout(request,buyer,address,'COD',items);
  await page.goto('/seller/products?inventory=low-stock');
  await expect(page.getByText('Còn 4',{exact:true})).toBeVisible();
  await page.getByRole('link',{name:/^A-/}).click();
  await page.getByRole('button',{name:/^Sửa SKU/}).click();
  await upload('Tải ảnh SKU');
  await page.getByLabel(/Ngừng bán SKU/).check();
  await page.getByRole('button',{name:'Lưu SKU'}).click();
  await expect(page.getByTestId('seller-total-stock')).toHaveText('0');
  expect((await quote()).status()).toBe(400);
  await data(await request.patch('/api/v1/orders/'+orders[0].id+'/status?status=CANCELLED',{headers:authorization(buyer)}));
  const current = await data(await request.get('/api/v1/seller/products/'+product.id,{headers}));
  expect(current.skus[0].stockQuantity).toBe(5);
  expect(current.stockQuantity).toBe(0);
  await page.getByRole('link',{name:'Lịch sử kho'}).click();
  await expect(page.getByText(/Hủy đơn ORD-/)).toBeVisible();
  await expect(page.getByText(/Đặt hàng ORD-/)).toBeVisible();
});
