import { axiosInstance } from '../api/axiosInstance';
import type {
  ApplicationRequest,
  ApplicationResponse,
  ApplicationSummaryResponse,
} from '../types/application';

export const applicationService = {
  async submitApplication(
    payload: ApplicationRequest,
  ): Promise<ApplicationResponse> {
    const response = await axiosInstance.post<ApplicationResponse>(
      '/applications',
      payload,
    );
    return response.data;
  },

  async getMyApplications(): Promise<ApplicationSummaryResponse[]> {
    const response = await axiosInstance.get<ApplicationSummaryResponse[]>(
      '/applications/me',
    );
    return response.data;
  },
};
