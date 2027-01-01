const BASE_URL = import.meta.env.VITE_API_URL || '/api'

// Read current CSRF token
function getCsrfToken() {
  const match = document.cookie.match(
    /(?:^|;\s*)XSRF-TOKEN=([^;]*)/
  )

  return match ? decodeURIComponent(match[1]) : ''
}

// Central API request handler
export async function apiRequest(
  endpoint,
  method = 'GET',
  body = null
) {
  const requestMethod = method.toUpperCase()

  const headers = {
    Accept: 'application/json',
  }

  if (body !== null) {
    headers['Content-Type'] = 'application/json'
  }

  // CSRF protection
  if (
    !['GET', 'HEAD', 'OPTIONS'].includes(requestMethod)
    && endpoint !== '/auth/login'
  ) {
    const csrfToken = getCsrfToken()

    if (!csrfToken) {
      throw new Error(
        'Security token missing. Please login again.'
      )
    }

    headers['X-XSRF-TOKEN'] = csrfToken
  }

  const options = {
    method: requestMethod,
    credentials: 'include',
    headers,
  }

  if (body !== null) {
    options.body = JSON.stringify(body)
  }

  let response

  try {
    response = await fetch(
      `${BASE_URL}${endpoint}`,
      options
    )
  } catch {
    throw new Error(
      'Unable to connect to the server. Please check your connection.'
    )
  }

  const contentType =
    response.headers.get('content-type') || ''

  let data = {}

  if (contentType.includes('application/json')) {
    data = await response.json()
  } else if (response.ok && response.status !== 204) {
    throw new Error(
      'Unexpected server response. Check API configuration.'
    )
  }

  if (!response.ok) {
    if (data.message) {
      throw new Error(data.message)
    }

    switch (response.status) {
      case 400:
        throw new Error('Invalid request.')

      case 401:
        throw new Error(
          'Authentication failed. Please login again.'
        )

      case 403:
        throw new Error(
          'Access denied or security token expired.'
        )

      case 404:
        throw new Error('Requested resource not found.')

      case 500:
        throw new Error('Internal server error.')

      case 502:
      case 503:
      case 504:
        throw new Error(
          'Backend service unavailable. Please try again shortly.'
        )

      default:
        throw new Error(
          `Request failed with status ${response.status}.`
        )
    }
  }

  return data
}

// Voice Agent
export function speakVoice(text, setVoiceStatus) {
  if (!text) return

  if (setVoiceStatus) {
    setVoiceStatus(text)
  }

  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel()

    const utterance = new SpeechSynthesisUtterance(text)

    window.speechSynthesis.speak(utterance)
  }
}