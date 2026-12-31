import { axiosInstance } from '../api/axiosInstance';
import type {
  CustomerCardSummary,
  CustomerProfileResponse,
} from '../types/customer';

export const customerService = {
  async getMyProfile(): Promise<CustomerProfileResponse> {
    const response = await axiosInstance.get<CustomerProfileResponse>(
      '/customers/me',
    );
    return response.data;
  },

  async getMyCards(): Promise<CustomerCardSummary[]> {
    const response = await axiosInstance.get<CustomerCardSummary[]>('/cards/me');
    return response.data;
  },
};
