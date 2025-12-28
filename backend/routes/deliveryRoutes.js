import express from "express"
import { deliveryController } from "../controllers/deliveryController.js"

const router = express.Router()

// POST /api/delivery/confirm - Confirm delivery with OTP
router.post("/confirm", deliveryController.confirmDelivery)

// GET /api/delivery/:shipment_id - Get shipment details
router.get("/:shipment_id", deliveryController.getShipment)

// GET /api/delivery - Get all shipments (for testing)
router.get("/", deliveryController.getAllShipments)

export default router
