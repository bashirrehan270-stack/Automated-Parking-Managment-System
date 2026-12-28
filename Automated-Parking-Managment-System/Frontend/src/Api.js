const BASE_URL = import.meta.env.VITE_API_URL || `http://${window.location.hostname}:8080/Api`;

function getCsrfToken() {
  const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]*)/);
  return match ? decodeURIComponent(match[1]) : '';
}

export async function apiRequest(endpoint, method = 'GET', body = null) {
  const headers = { 'Content-Type': 'application/json' };
  if (method !== 'GET') {
    headers['X-XSRF-TOKEN'] = getCsrfToken();
  }

  const options = {
    method,
    credentials: 'include',
    headers,
  };

  if (body) {
    options.body = JSON.stringify(body);
  }

  const response = await fetch(`${BASE_URL}${endpoint}`, options);
  const data = await response.json().catch(() => ({}));

  if (!response.ok) {
    throw new Error(data.message || 'Access Denied or Server Error');
  }

  return data;
}

export function speakVoice(text, setVoiceStatus) {
  if (!text) return;
  if (setVoiceStatus) setVoiceStatus(text);

  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.rate = 1;
    window.speechSynthesis.speak(utterance);
  }
}
