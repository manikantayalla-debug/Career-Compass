import { useCallback, useEffect, useRef, useState } from 'react'

const GRACE_PERIOD_SECONDS = 10

export default function useProctoring({
  assessmentId,
  enabled,
  initialStrikes = 0,
  maxStrikes = 3,
  onAutoSubmit,
}) {
  const [proctorReady, setProctorReady] = useState(false)
  const [lockedReason, setLockedReason] = useState('')
  const [graceSecondsLeft, setGraceSecondsLeft] = useState(GRACE_PERIOD_SECONDS)
  const [proctorError, setProctorError] = useState('')
  const [reportedStrikes, setReportedStrikes] = useState(null)
  const [warningMessage, setWarningMessage] = useState('')
  const strikeCount = reportedStrikes ?? initialStrikes

  const streamRef = useRef(null)
  const videoRef = useRef(null)
  const lastViolationAtRef = useRef(0)
  const stoppedRef = useRef(false)

  const stopProctoring = useCallback(() => {
    stoppedRef.current = true
    if (streamRef.current) {
      streamRef.current.getTracks().forEach((track) => track.stop())
      streamRef.current = null
    }
    if (videoRef.current) {
      videoRef.current.srcObject = null
      videoRef.current = null
    }
    if (document.fullscreenElement) {
      document.exitFullscreen().catch(() => {})
    }
  }, [])

  const captureSnapshot = useCallback(() => {
    const video = videoRef.current
    if (!video || video.readyState < 2 || !video.videoWidth) {
      return null
    }
    try {
      const canvas = document.createElement('canvas')
      const targetWidth = Math.min(960, video.videoWidth)
      canvas.width = targetWidth
      canvas.height = Math.max(
        360,
        Math.round((video.videoHeight / video.videoWidth) * targetWidth)
      )
      const ctx = canvas.getContext('2d')
      ctx.drawImage(video, 0, 0, canvas.width, canvas.height)
      return canvas.toDataURL('image/webp', 0.72)
    } catch {
      return null
    }
  }, [])

  const reportViolation = useCallback(
    async (violationType, lockText, forceBypassDebounce = false) => {
      if (!assessmentId || stoppedRef.current) return
      const now = Date.now()
      // Avoid double-striking when blur + fullscreenchange fire together
      if (!forceBypassDebounce && now - lastViolationAtRef.current < 1500) {
        if (lockText) setLockedReason(lockText)
        return
      }
      lastViolationAtRef.current = now
      if (lockText) {
        setLockedReason(lockText)
        setGraceSecondsLeft(GRACE_PERIOD_SECONDS)
      }

      const token = localStorage.getItem('cc_token')
      if (!token) return

      // Wait briefly so the OS/browser finishes exiting fullscreen or painting
      // the newly focused tab/background window before grabbing the frame.
      await new Promise((resolve) => window.setTimeout(resolve, 350))
      if (stoppedRef.current) return

      const snapshotData = captureSnapshot()
      try {
        const res = await fetch(`/api/assessments/${assessmentId}/violations`, {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({ violationType, snapshotData }),
        })
        if (!res.ok) return
        const payload = await res.json()
        setReportedStrikes(payload.strikeCount)
        if (payload.autoSubmitted) {
          setWarningMessage(
            `Maximum strikes (${payload.maxStrikes}) reached. Assessment auto-submitted.`
          )
          stopProctoring()
          if (onAutoSubmit) onAutoSubmit(payload)
        } else {
          setWarningMessage(
            `Proctoring strike ${payload.strikeCount}/${payload.maxStrikes}: ${lockText}`
          )
        }
      } catch {
        // Keep lock active even if network call fails
      }
    },
    [assessmentId, captureSnapshot, onAutoSubmit, stopProctoring]
  )

  const acquireScreenShare = useCallback(async () => {
    if (!navigator.mediaDevices?.getDisplayMedia) {
      throw new Error(
        'Screen sharing is not supported in this browser. Please use Chrome or Edge.'
      )
    }

    const stream = await navigator.mediaDevices.getDisplayMedia({
      video: { displaySurface: 'monitor' },
      audio: false,
    })

    const [videoTrack] = stream.getVideoTracks()
    const settings = videoTrack?.getSettings?.() || {}
    if (settings.displaySurface && settings.displaySurface !== 'monitor') {
      stream.getTracks().forEach((t) => t.stop())
      throw new Error(
        'Please share your ENTIRE SCREEN (Monitor), not a single browser tab or window.'
      )
    }

    const video = document.createElement('video')
    video.muted = true
    video.playsInline = true
    video.srcObject = stream
    await video.play().catch(() => {})

    videoTrack.onended = () => {
      if (!stoppedRef.current) {
        reportViolation(
          'GRACE_PERIOD_EXPIRED',
          'Screen sharing was stopped. Re-share your entire screen to continue.'
        )
      }
    }

    streamRef.current = stream
    videoRef.current = video
  }, [reportViolation])

  const startProctoring = useCallback(async () => {
    setProctorError('')
    stoppedRef.current = false
    try {
      if (!document.fullscreenElement) {
        await document.documentElement.requestFullscreen()
      }
      const hasLiveShare = streamRef.current
        ?.getVideoTracks()
        .some((t) => t.readyState === 'live')
      if (!hasLiveShare) {
        await acquireScreenShare()
      }
      if (!document.fullscreenElement) {
        try {
          await document.documentElement.requestFullscreen()
        } catch {
          throw new Error(
            'Screen share is active. Click "Hide" on the screen-sharing bar, then click the button once more to re-enter fullscreen.'
          )
        }
      }
      setProctorReady(true)
      setLockedReason('')
    } catch (err) {
      setProctorError(
        err?.message ||
          'Entire screen share and fullscreen permission are required to start.'
      )
    }
  }, [acquireScreenShare])

  useEffect(() => {
    if (!enabled || !proctorReady || !assessmentId) return

    function handleFullscreenChange() {
      if (!document.fullscreenElement && !stoppedRef.current) {
        reportViolation(
          'FULLSCREEN_EXIT',
          'You exited fullscreen mode. Return to fullscreen to continue.'
        )
      }
    }

    function handleVisibilityChange() {
      if (document.hidden && !stoppedRef.current) {
        reportViolation(
          'TAB_BLUR',
          'Tab switch detected. Return to the assessment tab and fullscreen.'
        )
      }
    }

    function handleWindowBlur() {
      if (!stoppedRef.current) {
        reportViolation(
          'WINDOW_MINIMIZE',
          'Focus moved outside the assessment window. Return to fullscreen to continue.'
        )
      }
    }

    document.addEventListener('fullscreenchange', handleFullscreenChange)
    document.addEventListener('visibilitychange', handleVisibilityChange)
    window.addEventListener('blur', handleWindowBlur)

    return () => {
      document.removeEventListener('fullscreenchange', handleFullscreenChange)
      document.removeEventListener('visibilitychange', handleVisibilityChange)
      window.removeEventListener('blur', handleWindowBlur)
    }
  }, [enabled, proctorReady, assessmentId, reportViolation])

  useEffect(() => {
    if (!lockedReason || !enabled || !assessmentId) return

    const timerId = window.setInterval(() => {
      setGraceSecondsLeft((prev) => {
        if (prev <= 1) {
          window.clearInterval(timerId)
          reportViolation(
            'GRACE_PERIOD_EXPIRED',
            'Grace period expired. Auto-submitting assessment...',
            true
          )
          return 0
        }
        return prev - 1
      })
    }, 1000)

    return () => window.clearInterval(timerId)
  }, [lockedReason, enabled, assessmentId, reportViolation])

  useEffect(() => {
    return () => {
      stopProctoring()
    }
  }, [stopProctoring])

  return {
    proctorReady,
    lockedReason,
    graceSecondsLeft,
    proctorError,
    strikeCount,
    maxStrikes,
    warningMessage,
    startProctoring,
    stopProctoring,
  }
}
