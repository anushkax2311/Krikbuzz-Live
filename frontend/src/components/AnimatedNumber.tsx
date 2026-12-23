import { animate, useReducedMotion } from 'framer-motion'
import { useEffect, useRef, useState } from 'react'

/** Counts from the previous value to the new one. Shows the final value straight away if motion is reduced. */
export function AnimatedNumber({ value }: { value: number }) {
  const reduced = useReducedMotion()
  const [shown, setShown] = useState(value)
  const from = useRef(value)
  useEffect(() => {
    if (reduced || from.current === value) { setShown(value); from.current = value; return }
    const controls = animate(from.current, value, { duration: 0.45, ease: 'easeOut', onUpdate: (v) => setShown(Math.round(v)) })
    from.current = value
    return () => controls.stop()
  }, [value, reduced])
  return <>{shown}</>
}
