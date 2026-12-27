const BASE_URL = 'http://localhost:8080/api';

export async function apiRequest(endpoint, method = 'GET', body = null) {
  const options = {
    method,
    credentials: 'include', // Sends & receives HttpOnly JWT Cookie automatically
    headers: { 'Content-Type': 'application/json' },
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
