// Logger middleware for request tracking
export const logger = (req, res, next) => {
  const timestamp = new Date().toISOString()
  console.log(`[${timestamp}] ${req.method} ${req.path}`)

  // Log response status after request completes
  const originalSend = res.send
  res.send = function (data) {
    console.log(`[${timestamp}] Response: ${res.statusCode}`)
    originalSend.call(this, data)
  }

  next()
}
