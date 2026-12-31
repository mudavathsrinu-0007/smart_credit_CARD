import axios from 'axios';
import { extractApiError } from '../../src/api/axiosInstance';

describe('extractApiError', () => {
  it('returns a valid server error response', () => {
    const error = new axios.AxiosError(
      'Request failed',
      'ERR_BAD_REQUEST',
      undefined,
      undefined,
      {
        data: {
          status: 400,
          code: 'VALIDATION_FAILED',
          message: 'Invalid application',
          fieldErrors: { email: 'Invalid email address' },
        },
        status: 400,
        statusText: 'Bad Request',
        headers: {},
        config: { headers: {} } as never,
      },
    );

    expect(extractApiError(error)).toEqual({
      status: 400,
      code: 'VALIDATION_FAILED',
      message: 'Invalid application',
      fieldErrors: { email: 'Invalid email address' },
    });
  });

  it('falls back safely when the server returns a non-object response', () => {
    const error = new axios.AxiosError(
      'Request failed',
      'ERR_INTERNAL_SERVER_ERROR',
      undefined,
      undefined,
      {
        data: 'Internal Server Error',
        status: 500,
        statusText: 'Internal Server Error',
        headers: {},
        config: { headers: {} } as never,
      },
    );

    expect(extractApiError(error)).toEqual({
      status: 500,
      code: 'UNKNOWN_ERROR',
      message: 'The SmartCredit server returned an invalid error response.',
    });
  });

  it('returns a network error response when no HTTP response exists', () => {
    const error = new axios.AxiosError(
      'Network Error',
      'ERR_NETWORK',
    );

    expect(extractApiError(error)).toEqual({
      status: 0,
      code: 'NETWORK_ERROR',
      message: 'Unable to reach the SmartCredit server. Please try again.',
    });
  });
});
