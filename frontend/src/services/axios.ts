import axios from 'axios'

/**
 * Axios client with CSRF token handling.
 * 
 * Spring Security expects the CSRF token in the X-XSRF-TOKEN header.
 * The token is read from the XSRF-TOKEN cookie.
 */
const axiosInstance = axios.create({
  baseURL: '/api/v1',
  withCredentials: true, // Send cookies with every request
  headers: {
    'Content-Type': 'application/json',
  },
})

// Request interceptor: attach CSRF token from cookie to request header
axiosInstance.interceptors.request.use(
  (config) => {
    // Read XSRF-TOKEN cookie and set X-XSRF-TOKEN header
    const csrfToken = document.cookie
      .split('; ')
      .find((row) => row.startsWith('XSRF-TOKEN='))
      ?.split('=')[1]

    if (csrfToken) {
      config.headers['X-XSRF-TOKEN'] = csrfToken
    }

    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// Response interceptor: handle common errors
axiosInstance.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      // Unauthorized - redirect to login
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export default axiosInstance
