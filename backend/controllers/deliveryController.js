import pool from "../config/database.js"

export const deliveryController = {
  // Verify shipment and OTP, then mark as delivered
  async confirmDelivery(req, res, next) {
    const connection = await pool.getConnection()

    try {
      const { shipment_id, otp_code, delivered_by } = req.body

      // Validation
      if (!shipment_id || !otp_code || !delivered_by) {
        return res.status(400).json({
          success: false,
          message: "Missing required fields: shipment_id, otp_code, and delivered_by are required",
        })
      }

      // Start transaction
      await connection.beginTransaction()

      // Check if shipment exists and get current status
      const [shipments] = await connection.execute("SELECT * FROM shipments WHERE shipment_id = ? FOR UPDATE", [
        shipment_id,
      ])

      if (shipments.length === 0) {
        await connection.rollback()
        return res.status(404).json({
          success: false,
          message: "Shipment ID not found",
        })
      }

      const shipment = shipments[0]

      // Check if already delivered
      if (shipment.status === "Delivered") {
        await connection.rollback()
        return res.status(400).json({
          success: false,
          message: "Shipment already marked as delivered",
        })
      }

      // Verify OTP
      if (shipment.otp_code !== otp_code) {
        await connection.rollback()
        return res.status(401).json({
          success: false,
          message: "Invalid OTP code",
        })
      }

      // Update shipment status to Delivered
      const deliveredAt = new Date()
      await connection.execute(
        `UPDATE shipments 
         SET status = 'Delivered', 
             delivered_at = ?, 
             delivered_by = ? 
         WHERE shipment_id = ?`,
        [deliveredAt, delivered_by, shipment_id],
      )

      // Commit transaction
      await connection.commit()

      // Log successful delivery
      console.log(`✅ Delivery confirmed: ${shipment_id} by ${delivered_by}`)

      res.status(200).json({
        success: true,
        message: "Delivery confirmed successfully",
        data: {
          shipment_id,
          customer_name: shipment.customer_name,
          delivered_at: deliveredAt,
          delivered_by,
        },
      })
    } catch (error) {
      await connection.rollback()
      console.error("Delivery confirmation error:", error)
      next(error)
    } finally {
      connection.release()
    }
  },

  // Get shipment details
  async getShipment(req, res, next) {
    try {
      const { shipment_id } = req.params

      const [shipments] = await pool.execute(
        "SELECT id, shipment_id, customer_name, status, delivered_at, delivered_by, created_at FROM shipments WHERE shipment_id = ?",
        [shipment_id],
      )

      if (shipments.length === 0) {
        return res.status(404).json({
          success: false,
          message: "Shipment not found",
        })
      }

      res.status(200).json({
        success: true,
        data: shipments[0],
      })
    } catch (error) {
      next(error)
    }
  },

  // Get all shipments (for testing/admin)
  async getAllShipments(req, res, next) {
    try {
      const [shipments] = await pool.execute(
        "SELECT id, shipment_id, customer_name, status, delivered_at, delivered_by, created_at FROM shipments ORDER BY created_at DESC",
      )

      res.status(200).json({
        success: true,
        count: shipments.length,
        data: shipments,
      })
    } catch (error) {
      next(error)
    }
  },
}
