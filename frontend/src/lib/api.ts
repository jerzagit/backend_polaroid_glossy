import axios from 'axios';

const API_URL = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080/api';

const api = axios.create({
  baseURL: API_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  if (typeof window !== 'undefined') {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      if (typeof window !== 'undefined') {
        localStorage.removeItem('token');
        localStorage.removeItem('user');
        if (window.location.pathname !== '/login') {
          window.location.href = '/login';
        }
      }
    }
    return Promise.reject(error);
  }
);

export const authAPI = {
  login: (email: string, password: string) =>
    api.post('/auth/login', { email, password }),
  register: (data: { email: string; password: string; name: string; phone?: string }) =>
    api.post('/auth/register', data),
  me: () => api.get('/auth/me'),
  updateProfile: (data: { name?: string; phone?: string }) =>
    api.put('/auth/profile', data),
};

export const orderAPI = {
  getAll: (page = 0, size = 20, filters: Record<string, string> = {}) =>
    api.get('/admin/orders', { params: { page, size, ...filters } }),
  getById: (id: string) => api.get(`/admin/orders/${id}`),
  getMyOrders: () => api.get('/orders/my'),
  updateStatus: (id: string, status: string, message?: string) =>
    api.patch(`/admin/orders/${id}/status`, { status, message }),
  verifyPayment: (orderNumber: string, data: { action: string; proofKey: string; amountReceived?: number; reference?: string; notes?: string; reason?: string; fundsConfirmed?: boolean }) =>
    api.post(`/admin/orders/${orderNumber}/verify-payment`, data),
  paymentReview: (id: string) => api.get(`/files/payment-proof/${id}`),
  // Re-signs the receipt on demand: the URL inside the review payload expires after five minutes,
  // which blanks the image for a seller who leaves the dashboard open.
  paymentProofLink: (orderNumber: string) => api.get(`/admin/orders/${orderNumber}/payment-proof-url`),
  // Mints a fresh ToyyibPay bill for an unpaid order and restarts its 24h payment window.
  reissuePaymentLink: (orderNumber: string) => api.post(`/admin/orders/${orderNumber}/payment-link`),
  uploadPaymentProof: (id: string, file: File, reference: string) => {
    const data = new FormData();
    data.append('file', file);
    data.append('orderId', id);
    data.append('reference', reference);
    return api.post('/files/payment-proof', data, { headers: { 'Content-Type': undefined } });
  },
  updateTracking: (id: string, trackingNumber: string) =>
    api.patch(`/admin/orders/${id}/tracking`, { trackingNumber }),
  addNotes: (id: string, notes: string) =>
    api.post(`/admin/orders/${id}/notes`, { notes }),
};

export const userAPI = {
  getAll: (page = 0, size = 20) =>
    api.get('/admin/users', { params: { page, size } }),
  getById: (id: string) => api.get(`/admin/users/${id}`),
  updateRole: (id: string, role: string) =>
    api.patch(`/admin/users/${id}/role`, { role }),
};

export const statsAPI = {
  getOverview: (filters: Record<string, string> = {}) =>
    api.get('/admin/stats/overview', { params: filters }),
  getSales: (from?: string, to?: string) =>
    api.get('/admin/stats/sales', { params: { from, to } }),
  getOrdersByStatus: () => api.get('/admin/stats/orders-by-status'),
  getTopSizes: () => api.get('/admin/stats/top-sizes'),
};

export const catalogAPI = {
  updateImages: (id: number, images: string[]) =>
    api.put(`/admin/catalog/products/${id}/images`, { images }),
  uploadImage: (id: number, file: File) => {
    const data = new FormData();
    data.append('file', file);
    return api.post(`/admin/catalog/products/${id}/images`, data, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
  },
  getProducts: () => api.get('/admin/catalog/products'),
  getProduct: (id: number) => api.get(`/admin/catalog/products/${id}`),
  setVariantCover: (variantId: number, coverImageUrl: string | null) =>
    api.put(`/admin/catalog/variants/${variantId}/cover`, { coverImageUrl }),
  createProduct: (data: Record<string, unknown>) =>
    api.post('/admin/catalog/products', data),
  updateProduct: (id: number, data: Record<string, unknown>) =>
    api.patch(`/admin/catalog/products/${id}`, data),
  createVariant: (productId: number, data: Record<string, unknown>) =>
    api.post(`/admin/catalog/products/${productId}/variants`, data),
  updateVariant: (variantId: number, data: Record<string, unknown>) =>
    api.patch(`/admin/catalog/variants/${variantId}`, data),
  createPackage: (variantId: number, data: Record<string, unknown>) =>
    api.post(`/admin/catalog/variants/${variantId}/packages`, data),
  updatePackage: (packageId: number, data: Record<string, unknown>) =>
    api.patch(`/admin/catalog/packages/${packageId}`, data),
};

export const fileAPI = {
  listByOrder: (orderId: string) =>
    api.get(`/files/order/${orderId}`),
  downloadAll: (orderId: string) =>
    api.get(`/files/order/${orderId}/download`, { responseType: 'blob' }),
};

export default api;
