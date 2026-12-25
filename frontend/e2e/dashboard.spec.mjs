import {test, expect} from '@playwright/test';
import {randomUUID} from 'node:crypto';
import {login, register, data, authorization, addAddress, checkout, signedPayment, sql} from './helpers.mjs';

test('seller charts show only own paid orders, including on a phone, and admin sees platform totals', async ({page,request}) => {
  const seller = await register(request,'report-seller','ROLE_SELLER');
  const shopName = 'Shop ' + randomUUID();
  const headers = authorization(seller);
  await data(await request.post('/api/v1/shops/me',{headers,data:{shopName}}),201);
  const category = (await data(await request.get('/api/v1/categories/tree')))[0];
  const name = 'Report ' + randomUUID();
  const product = await data(await request.post('/api/v1/seller/products',{headers,data:{
    product:{name,categoryId:category.id,status:'ACTIVE'},
    skus:[{skuCode:randomUUID(),price:100000,stockQuantity:5,attributes:{}}]
  }}),201);
  const buyer = await register(request,'report-buyer');
  const address = await addAddress(request,buyer);
  const {orders:[order]} = await checkout(request,buyer,address,'VNPAY',[{skuId:product.skus[0].id,quantity:2}]);
  expect((await request.get('/api/v1/dashboard',{headers:authorization(buyer)})).status()).toBe(403);
  const report = () => request.get('/api/v1/dashboard?days=7&shopId=9001',{headers}).then(r => data(r));
  expect(Number((await report()).paidAmount)).toBe(0);
  const ipn = await request.get('/api/v1/payments/vnpay-ipn',{params:signedPayment(order)});
  expect((await ipn.json()).RspCode).toBe('00');
  const mine = await report();
  expect(mine.orders).toBe(1);
  expect(mine.platform ?? null).toBeNull();
  expect(mine.operations.lowStock).toBe(1);
  expect(mine.topProducts[0].quantity).toBe(2);
  await login(page,seller);
  await page.getByRole('link',{name:/Tổng quan bán hàng/}).click();
  await expect(page.getByTestId('paid-total')).toContainText('230.000');
  await expect(page.getByText(name,{exact:true})).toBeVisible();
  await expect(page.getByRole('heading',{name:'Đối soát COD'})).toHaveCount(0);
  await page.getByRole('button',{name:'30 ngày'}).click();
  await page.getByText('Xem bảng từng ngày').click();
  await expect(page.locator('tbody tr')).toHaveCount(30);
  await page.getByText('Xem bảng từng ngày').click();
  await page.screenshot({path:test.info().outputPath('seller-dashboard.png'),fullPage:true});
  await page.setViewportSize({width:390,height:844});
  await page.getByRole('button',{name:'90 ngày'}).click();
  await expect(page.getByTestId('paid-total')).toContainText('230.000');
  await expect(page.getByRole('button',{name:'Số đơn',exact:true})).toBeVisible();
  await page.getByRole('button',{name:'Số đơn',exact:true}).click();
  await page.evaluate(() => window.scrollTo({top:0,behavior:'instant'}));
  for (const selector of ['main', 'header', 'html']) {
    expect(await page.locator(selector).evaluate(el=>el.scrollWidth<=el.clientWidth+1), selector).toBeTruthy();
  }
  await expect(page.locator('header a[href="/cart"]')).toBeInViewport({ratio:1});
  await page.screenshot({path:test.info().outputPath('seller-mobile.png'),fullPage:true});
  await page.goto('/profile');
  await page.getByRole('button',{name:'Đăng xuất',exact:true}).click();
  await page.setViewportSize({width:1280,height:900});
  const admin = await register(request,'report-admin');
  sql(`UPDATE users SET role='ROLE_ADMIN' WHERE id=${Number(admin.userId)} AND email='${admin.email}';`);
  await login(page,{...admin,role:'ROLE_ADMIN'});
  await page.getByRole('link',{name:'Tổng quan toàn sàn'}).click();
  await expect(page.getByRole('heading',{name:'Quy mô sàn hiện tại'})).toBeVisible();
  await expect(page.getByRole('heading',{name:'Đối soát COD'})).toBeVisible();
  await page.screenshot({path:test.info().outputPath('admin-dashboard.png'),fullPage:true});
});
