import { axiosInstance } from '../api/axiosInstance';
import type { ChangePinRequest } from '../types/auth';

export const cardService = {
  async changePin(payload: ChangePinRequest): Promise<void> {
    await axiosInstance.post('/cards/change-pin', payload);
  },
};
