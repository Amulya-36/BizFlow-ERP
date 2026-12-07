import axios from 'axios';

export type Role = 'ADMIN' | 'STAFF';
export type Profile = { token: string; role: Role; userId: number; tenantId: number; userName: string; companyName: string; email: string };
export type Product = { id: number; name: string; sku: string; unitPrice: number; taxRate: number; stockQuantity: number; lowStockThreshold: number };
export type Customer = { id: number; name: string; email?: string; phone?: string; gstNumber?: string; billingAddress?: string };
export type Invoice = { id: number; invoiceNumber: string; customerName: string; issuedDate: string; status: 'PAID' | 'PENDING'; grandTotal: number };
export type Expense = { id: number; vendorName: string; category: string; amount: number; gstPaid: number; expenseDate: string; aiExtracted: boolean };
export type Staff = { id: number; name: string; email: string; role: Role; active: boolean };
export type Summary = {
  totalRevenue: number; pendingReceivables: number; totalExpenses: number; netProfit: number; lowStockCount: number;
  monthlySeries: {month: string; income: number; expenses: number}[];
  recentActivity: {id: number; userName: string; action: string; createdAt: string}[];
};

const profileKey = 'tenantflow.profile';
export function readProfile(): Profile | null {
  try { return JSON.parse(localStorage.getItem(profileKey) || 'null'); }
  catch { return null; }
}
export function saveProfile(profile: Profile | null) {
  if (profile) localStorage.setItem(profileKey, JSON.stringify(profile));
  else localStorage.removeItem(profileKey);
  window.dispatchEvent(new Event('tenantflow-auth'));
}
export const api = axios.create({baseURL: import.meta.env.VITE_API_URL ?? 'http://localhost:8080', timeout: 45000});
api.interceptors.request.use(config => {
  const token = readProfile()?.token;
  if (token) config.headers.set('Authorization', 'Bearer ' + token);
  return config;
});
api.interceptors.response.use(response => response, error => {
  const token = readProfile()?.token;
  if (error.response?.status === 401 && token && error.config?.headers?.Authorization === 'Bearer ' + token
    && !error.config?.url?.startsWith('/api/auth/')) saveProfile(null);
  return Promise.reject(error);
});
export function message(error: unknown) {
  if (axios.isAxiosError(error)) return error.response?.data?.message
    || (error.response?.status === 403 ? 'You do not have permission for this action.' : 'The request failed. Please try again.');
  return error instanceof Error ? error.message : 'Something went wrong.';
}
export const money = (amount: number) => new Intl.NumberFormat('en-IN', {style: 'currency', currency: 'INR', maximumFractionDigits: 2}).format(amount);
export const dateLabel = (date: string) => new Intl.DateTimeFormat('en-IN', {dateStyle: 'medium', timeZone: 'Asia/Kolkata'}).format(new Date(date));
export const today = () => new Intl.DateTimeFormat('en-CA', {timeZone: 'Asia/Kolkata', year: 'numeric', month: '2-digit', day: '2-digit'}).format(new Date());
