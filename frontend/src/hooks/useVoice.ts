import { useEffect, useRef, useState } from 'react'

interface Recognition {
  lang: string
  onresult: ((event: { results: ArrayLike<ArrayLike<{ transcript: string }>> }) => void) | null
  onerror: ((event: { error: string }) => void) | null
  onend: (() => void) | null
  start: () => void
  abort: () => void
}

const Engine = (window as unknown as { SpeechRecognition?: new () => Recognition; webkitSpeechRecognition?: new () => Recognition })
const Recognizer = Engine.SpeechRecognition ?? Engine.webkitSpeechRecognition

/** One spoken question at a time, using the browser's own speech recognition. */
export function useVoice(onQuestion: (text: string) => void, onError: (message: string) => void) {
  const [listening, setListening] = useState(false)
  const current = useRef<Recognition | null>(null)
  useEffect(() => () => { current.current?.abort(); window.speechSynthesis?.cancel() }, [])

  function listen() {
    if (!Recognizer) return
    if (listening) return current.current?.abort()
    window.speechSynthesis?.cancel()
    const recognition = new Recognizer()
    recognition.lang = 'en-IN'
    recognition.onresult = (event) => onQuestion(event.results[0][0].transcript)
    recognition.onerror = (event) => {
      if (event.error !== 'aborted') onError(event.error === 'not-allowed' ? 'Allow the microphone to ask by voice.' : 'Did not catch that. Try again.')
    }
    recognition.onend = () => setListening(false)
    current.current = recognition
    setListening(true)
    recognition.start()
  }

  return { supported: Boolean(Recognizer), listening, listen }
}

export function speak(text: string) {
  if (window.speechSynthesis) window.speechSynthesis.speak(new SpeechSynthesisUtterance(text))
}
