package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight 24dp Material vector icons so the app does not bundle the ~13 MB
 * material-icons-extended artifact in APK builds.
 */
object HisabIcons {

  private fun vector(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
      name = name,
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply(block).build()

  private val fill = SolidColor(Color.Black)

  val DashboardFilled: ImageVector by lazy {
    vector("DashboardFilled") {
      path(fill = fill) {
        moveTo(3f, 13f); horizontalLineTo(11f); verticalLineTo(3f); horizontalLineTo(3f); close()
        moveTo(3f, 21f); horizontalLineTo(11f); verticalLineTo(15f); horizontalLineTo(3f); close()
        moveTo(13f, 21f); horizontalLineTo(21f); verticalLineTo(11f); horizontalLineTo(13f); close()
        moveTo(13f, 3f); verticalLineTo(9f); horizontalLineTo(21f); verticalLineTo(3f); close()
      }
    }
  }

  val DashboardOutlined: ImageVector by lazy {
    vector("DashboardOutlined") {
      path(fill = fill, pathFillType = PathFillType.EvenOdd) {
        moveTo(3f, 3f); horizontalLineTo(11f); verticalLineTo(13f); horizontalLineTo(3f); close()
        moveTo(5f, 5f); verticalLineTo(11f); horizontalLineTo(9f); verticalLineTo(5f); close()
        moveTo(13f, 3f); horizontalLineTo(21f); verticalLineTo(9f); horizontalLineTo(13f); close()
        moveTo(15f, 5f); verticalLineTo(7f); horizontalLineTo(19f); verticalLineTo(5f); close()
        moveTo(13f, 11f); horizontalLineTo(21f); verticalLineTo(21f); horizontalLineTo(13f); close()
        moveTo(15f, 13f); verticalLineTo(19f); horizontalLineTo(19f); verticalLineTo(13f); close()
        moveTo(3f, 15f); horizontalLineTo(11f); verticalLineTo(21f); horizontalLineTo(3f); close()
        moveTo(5f, 17f); verticalLineTo(19f); horizontalLineTo(9f); verticalLineTo(17f); close()
      }
    }
  }

  val WalletFilled: ImageVector by lazy {
    vector("WalletFilled") {
      path(fill = fill) {
        moveTo(21f, 7f); verticalLineTo(5f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
        horizontalLineTo(5f); curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(19f)
        curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f); horizontalLineTo(19f)
        curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(17f); horizontalLineTo(12f)
        curveTo(10.9f, 17f, 10f, 16.1f, 10f, 15f); verticalLineTo(9f)
        curveTo(10f, 7.9f, 10.9f, 7f, 12f, 7f); horizontalLineTo(21f); close()
        moveTo(12f, 9f); verticalLineTo(15f); horizontalLineTo(22f); verticalLineTo(9f); horizontalLineTo(12f); close()
        moveTo(16f, 13.5f); curveTo(15.17f, 13.5f, 14.5f, 12.83f, 14.5f, 12f)
        curveTo(14.5f, 11.17f, 15.17f, 10.5f, 16f, 10.5f)
        curveTo(16.83f, 10.5f, 17.5f, 11.17f, 17.5f, 12f)
        curveTo(17.5f, 12.83f, 16.83f, 13.5f, 16f, 13.5f); close()
      }
    }
  }

  val WalletOutlined: ImageVector by lazy {
    vector("WalletOutlined") {
      path(fill = fill) {
        moveTo(21f, 7.28f); verticalLineTo(5f); curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f)
        horizontalLineTo(5f); curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(19f)
        curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f); horizontalLineTo(19f)
        curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(16.72f)
        curveTo(21.59f, 16.37f, 22f, 15.74f, 22f, 15f); verticalLineTo(9f)
        curveTo(22f, 8.26f, 21.59f, 7.63f, 21f, 7.28f); close()
        moveTo(20f, 9f); verticalLineTo(15f); horizontalLineTo(13f); verticalLineTo(9f); horizontalLineTo(20f); close()
        moveTo(5f, 19f); verticalLineTo(5f); horizontalLineTo(19f); verticalLineTo(7f)
        horizontalLineTo(13f); curveTo(11.9f, 7f, 11f, 7.9f, 11f, 9f); verticalLineTo(15f)
        curveTo(11f, 16.1f, 11.9f, 17f, 13f, 17f); horizontalLineTo(19f); verticalLineTo(19f); horizontalLineTo(5f); close()
        moveTo(16f, 13.5f); curveTo(15.17f, 13.5f, 14.5f, 12.83f, 14.5f, 12f)
        curveTo(14.5f, 11.17f, 15.17f, 10.5f, 16f, 10.5f)
        curveTo(16.83f, 10.5f, 17.5f, 11.17f, 17.5f, 12f)
        curveTo(17.5f, 12.83f, 16.83f, 13.5f, 16f, 13.5f); close()
      }
    }
  }

  val WorkFilled: ImageVector by lazy {
    vector("WorkFilled") {
      path(fill = fill) {
        moveTo(20f, 6f); horizontalLineTo(16f); verticalLineTo(4f)
        curveTo(16f, 2.89f, 15.11f, 2f, 14f, 2f); horizontalLineTo(10f)
        curveTo(8.89f, 2f, 8f, 2.89f, 8f, 4f); verticalLineTo(6f); horizontalLineTo(4f)
        curveTo(2.89f, 6f, 2.01f, 6.89f, 2.01f, 8f); lineTo(2f, 19f)
        curveTo(2f, 20.11f, 2.89f, 21f, 4f, 21f); horizontalLineTo(20f)
        curveTo(21.11f, 21f, 22f, 20.11f, 22f, 19f); verticalLineTo(8f)
        curveTo(22f, 6.89f, 21.11f, 6f, 20f, 6f); close()
        moveTo(14f, 6f); horizontalLineTo(10f); verticalLineTo(4f); horizontalLineTo(14f); verticalLineTo(6f); close()
      }
    }
  }

  val WorkOutlined: ImageVector by lazy {
    vector("WorkOutlined") {
      path(fill = fill) {
        moveTo(20f, 6f); horizontalLineTo(16f); verticalLineTo(4f)
        curveTo(16f, 2.89f, 15.11f, 2f, 14f, 2f); horizontalLineTo(10f)
        curveTo(8.89f, 2f, 8f, 2.89f, 8f, 4f); verticalLineTo(6f); horizontalLineTo(4f)
        curveTo(2.89f, 6f, 2.01f, 6.89f, 2.01f, 8f); lineTo(2f, 19f)
        curveTo(2f, 20.11f, 2.89f, 21f, 4f, 21f); horizontalLineTo(20f)
        curveTo(21.11f, 21f, 22f, 20.11f, 22f, 19f); verticalLineTo(8f)
        curveTo(22f, 6.89f, 21.11f, 6f, 20f, 6f); close()
        moveTo(10f, 4f); horizontalLineTo(14f); verticalLineTo(6f); horizontalLineTo(10f); verticalLineTo(4f); close()
        moveTo(20f, 19f); horizontalLineTo(4f); verticalLineTo(8f); horizontalLineTo(20f); verticalLineTo(19f); close()
      }
    }
  }

  val ReportsFilled: ImageVector by lazy {
    vector("ReportsFilled") {
      path(fill = fill) {
        moveTo(19f, 3f); horizontalLineTo(5f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(19f)
        curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); horizontalLineTo(19f)
        curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(5f)
        curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
        moveTo(9f, 17f); horizontalLineTo(7f); verticalLineTo(10f); horizontalLineTo(9f); verticalLineTo(17f); close()
        moveTo(13f, 17f); horizontalLineTo(11f); verticalLineTo(7f); horizontalLineTo(13f); verticalLineTo(17f); close()
        moveTo(17f, 17f); horizontalLineTo(15f); verticalLineTo(13f); horizontalLineTo(17f); verticalLineTo(17f); close()
      }
    }
  }

  val ReportsOutlined: ImageVector by lazy {
    vector("ReportsOutlined") {
      path(fill = fill) {
        moveTo(19f, 3f); horizontalLineTo(5f); curveTo(3.9f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(19f)
        curveTo(3f, 20.1f, 3.9f, 21f, 5f, 21f); horizontalLineTo(19f)
        curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(5f)
        curveTo(21f, 3.9f, 20.1f, 3f, 19f, 3f); close()
        moveTo(19f, 19f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineTo(19f); verticalLineTo(19f); close()
        moveTo(7f, 10f); horizontalLineTo(9f); verticalLineTo(17f); horizontalLineTo(7f); close()
        moveTo(11f, 7f); horizontalLineTo(13f); verticalLineTo(17f); horizontalLineTo(11f); close()
        moveTo(15f, 13f); horizontalLineTo(17f); verticalLineTo(17f); horizontalLineTo(15f); close()
      }
    }
  }

  val Calendar: ImageVector by lazy {
    vector("Calendar") {
      path(fill = fill) {
        moveTo(19f, 4f); horizontalLineTo(18f); verticalLineTo(2f); horizontalLineTo(16f); verticalLineTo(4f)
        horizontalLineTo(8f); verticalLineTo(2f); horizontalLineTo(6f); verticalLineTo(4f); horizontalLineTo(5f)
        curveTo(3.89f, 4f, 3.01f, 4.9f, 3.01f, 6f); lineTo(3f, 20f)
        curveTo(3f, 21.1f, 3.89f, 22f, 5f, 22f); horizontalLineTo(19f)
        curveTo(20.1f, 22f, 21f, 21.1f, 21f, 20f); verticalLineTo(6f)
        curveTo(21f, 4.9f, 20.1f, 4f, 19f, 4f); close()
        moveTo(19f, 20f); horizontalLineTo(5f); verticalLineTo(10f); horizontalLineTo(19f); verticalLineTo(20f); close()
        moveTo(7f, 12f); horizontalLineTo(12f); verticalLineTo(17f); horizontalLineTo(7f); close()
      }
    }
  }

  val DeleteOutline: ImageVector by lazy {
    vector("DeleteOutline") {
      path(fill = fill) {
        moveTo(6f, 19f); curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f); horizontalLineTo(16f)
        curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f); verticalLineTo(7f); horizontalLineTo(6f); verticalLineTo(19f); close()
        moveTo(8f, 9f); horizontalLineTo(16f); verticalLineTo(19f); horizontalLineTo(8f); verticalLineTo(9f); close()
        moveTo(15.5f, 4f); lineTo(14.5f, 3f); horizontalLineTo(9.5f); lineTo(8.5f, 4f)
        horizontalLineTo(5f); verticalLineTo(6f); horizontalLineTo(19f); verticalLineTo(4f); horizontalLineTo(15.5f); close()
      }
    }
  }

  val Download: ImageVector by lazy {
    vector("Download") {
      path(fill = fill) {
        moveTo(5f, 20f); horizontalLineTo(19f); verticalLineTo(18f); horizontalLineTo(5f); close()
        moveTo(19f, 9f); horizontalLineTo(15f); verticalLineTo(3f); horizontalLineTo(9f); verticalLineTo(9f)
        horizontalLineTo(5f); lineTo(12f, 16f); lineTo(19f, 9f); close()
      }
    }
  }

  val UploadFile: ImageVector by lazy {
    vector("UploadFile") {
      path(fill = fill) {
        moveTo(14f, 2f); horizontalLineTo(6f); curveTo(4.9f, 2f, 4.01f, 2.9f, 4.01f, 4f)
        lineTo(4f, 20f); curveTo(4f, 21.1f, 4.89f, 22f, 5.99f, 22f); horizontalLineTo(18f)
        curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); verticalLineTo(8f); lineTo(14f, 2f); close()
        moveTo(18f, 20f); horizontalLineTo(6f); verticalLineTo(4f); horizontalLineTo(13f); verticalLineTo(9f)
        horizontalLineTo(18f); verticalLineTo(20f); close()
        moveTo(8f, 15.01f); lineTo(9.41f, 16.42f); lineTo(11f, 14.84f); verticalLineTo(19f)
        horizontalLineTo(13f); verticalLineTo(14.84f); lineTo(14.59f, 16.43f); lineTo(16f, 15.01f)
        lineTo(12.01f, 11f); close()
      }
    }
  }

  val Save: ImageVector by lazy {
    vector("Save") {
      path(fill = fill) {
        moveTo(17f, 3f); horizontalLineTo(5f); curveTo(3.89f, 3f, 3f, 3.9f, 3f, 5f); verticalLineTo(19f)
        curveTo(3f, 20.1f, 3.89f, 21f, 5f, 21f); horizontalLineTo(19f)
        curveTo(20.1f, 21f, 21f, 20.1f, 21f, 19f); verticalLineTo(7f); lineTo(17f, 3f); close()
        moveTo(12f, 19f); curveTo(10.34f, 19f, 9f, 17.66f, 9f, 16f)
        curveTo(9f, 14.34f, 10.34f, 13f, 12f, 13f)
        curveTo(13.66f, 13f, 15f, 14.34f, 15f, 16f)
        curveTo(15f, 17.66f, 13.66f, 19f, 12f, 19f); close()
        moveTo(15f, 9f); horizontalLineTo(5f); verticalLineTo(5f); horizontalLineTo(15f); verticalLineTo(9f); close()
      }
    }
  }

  val FolderOpen: ImageVector by lazy {
    vector("FolderOpen") {
      path(fill = fill) {
        moveTo(20f, 6f); horizontalLineTo(12f); lineTo(10f, 4f); horizontalLineTo(4f)
        curveTo(2.9f, 4f, 2.01f, 4.9f, 2.01f, 6f); lineTo(2f, 18f)
        curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f); horizontalLineTo(20f)
        curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f); verticalLineTo(8f)
        curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f); close()
        moveTo(20f, 18f); horizontalLineTo(4f); verticalLineTo(8f); horizontalLineTo(20f); verticalLineTo(18f); close()
      }
    }
  }

  val PictureAsPdf: ImageVector by lazy {
    vector("PictureAsPdf") {
      path(fill = fill) {
        moveTo(20f, 2f); horizontalLineTo(8f); curveTo(6.9f, 2f, 6f, 2.9f, 6f, 4f); verticalLineTo(16f)
        curveTo(6f, 17.1f, 6.9f, 18f, 8f, 18f); horizontalLineTo(20f)
        curveTo(21.1f, 18f, 22f, 17.1f, 22f, 16f); verticalLineTo(4f)
        curveTo(22f, 2.9f, 21.1f, 2f, 20f, 2f); close()
        moveTo(20f, 16f); horizontalLineTo(8f); verticalLineTo(4f); horizontalLineTo(20f); verticalLineTo(16f); close()
        moveTo(4f, 6f); horizontalLineTo(2f); verticalLineTo(20f)
        curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f); horizontalLineTo(18f); verticalLineTo(20f)
        horizontalLineTo(4f); verticalLineTo(6f); close()
        moveTo(10f, 7f); horizontalLineTo(18f); verticalLineTo(9f); horizontalLineTo(10f); close()
        moveTo(10f, 11f); horizontalLineTo(16f); verticalLineTo(13f); horizontalLineTo(10f); close()
      }
    }
  }

  val RadioButtonUnchecked: ImageVector by lazy {
    vector("RadioButtonUnchecked") {
      path(fill = fill) {
        moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
        curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
        curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
        curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
        moveTo(12f, 20f); curveTo(7.58f, 20f, 4f, 16.42f, 4f, 12f)
        curveTo(4f, 7.58f, 7.58f, 4f, 12f, 4f)
        curveTo(16.42f, 4f, 20f, 7.58f, 20f, 12f)
        curveTo(20f, 16.42f, 16.42f, 20f, 12f, 20f); close()
      }
    }
  }

  val Handshake: ImageVector by lazy {
    vector("Handshake") {
      path(fill = fill) {
        moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
        curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
        curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
        curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
        moveTo(13f, 17f); horizontalLineTo(11f); verticalLineTo(15f); horizontalLineTo(13f); verticalLineTo(17f); close()
        moveTo(13f, 13f); horizontalLineTo(11f); verticalLineTo(7f); horizontalLineTo(13f); verticalLineTo(13f); close()
      }
    }
  }

  val Restaurant: ImageVector by lazy {
    vector("Restaurant") {
      path(fill = fill) {
        moveTo(11f, 9f); horizontalLineTo(9f); verticalLineTo(2f); horizontalLineTo(7f); verticalLineTo(9f)
        horizontalLineTo(5f); verticalLineTo(2f); horizontalLineTo(3f); verticalLineTo(9f)
        curveTo(3f, 11.12f, 4.66f, 12.84f, 6.75f, 12.97f); verticalLineTo(22f); horizontalLineTo(9.25f)
        verticalLineTo(12.97f); curveTo(11.34f, 12.84f, 13f, 11.12f, 13f, 9f); verticalLineTo(2f)
        horizontalLineTo(11f); verticalLineTo(9f); close()
        moveTo(16f, 6f); verticalLineTo(14f); horizontalLineTo(18.5f); verticalLineTo(22f)
        horizontalLineTo(21f); verticalLineTo(2f); curveTo(18.24f, 2f, 16f, 4.24f, 16f, 6f); close()
      }
    }
  }

  val DirectionsCar: ImageVector by lazy {
    vector("DirectionsCar") {
      path(fill = fill) {
        moveTo(18.92f, 6.01f); curveTo(18.72f, 5.42f, 18.16f, 5f, 17.5f, 5f); horizontalLineTo(6.5f)
        curveTo(5.84f, 5f, 5.29f, 5.42f, 5.08f, 6.01f); lineTo(3f, 12f); verticalLineTo(20f)
        curveTo(3f, 20.55f, 3.45f, 21f, 4f, 21f); horizontalLineTo(5f)
        curveTo(5.55f, 21f, 6f, 20.55f, 6f, 20f); verticalLineTo(19f); horizontalLineTo(18f); verticalLineTo(20f)
        curveTo(18f, 20.55f, 18.45f, 21f, 19f, 21f); horizontalLineTo(20f)
        curveTo(20.55f, 21f, 21f, 20.55f, 21f, 20f); verticalLineTo(12f); lineTo(18.92f, 6.01f); close()
        moveTo(6.85f, 7f); horizontalLineTo(17.14f); lineTo(18.22f, 10.11f); horizontalLineTo(5.77f); close()
        moveTo(19f, 17f); horizontalLineTo(5f); verticalLineTo(12f); horizontalLineTo(19f); verticalLineTo(17f); close()
      }
    }
  }

  val ShoppingBag: ImageVector by lazy {
    vector("ShoppingBag") {
      path(fill = fill) {
        moveTo(18f, 6f); horizontalLineTo(16f); curveTo(16f, 3.79f, 14.21f, 2f, 12f, 2f)
        curveTo(9.79f, 2f, 8f, 3.79f, 8f, 6f); horizontalLineTo(6f)
        curveTo(4.9f, 6f, 4f, 6.9f, 4f, 8f); verticalLineTo(20f)
        curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f); horizontalLineTo(18f)
        curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); verticalLineTo(8f)
        curveTo(20f, 6.9f, 19.1f, 6f, 18f, 6f); close()
        moveTo(12f, 4f); curveTo(13.1f, 4f, 14f, 4.9f, 14f, 6f); horizontalLineTo(10f)
        curveTo(10f, 4.9f, 10.9f, 4f, 12f, 4f); close()
      }
    }
  }

  val ReceiptLong: ImageVector by lazy {
    vector("ReceiptLong") {
      path(fill = fill) {
        moveTo(19.5f, 3.5f); lineTo(18f, 2f); lineTo(16.5f, 3.5f); lineTo(15f, 2f)
        lineTo(13.5f, 3.5f); lineTo(12f, 2f); lineTo(10.5f, 3.5f); lineTo(9f, 2f)
        lineTo(7.5f, 3.5f); lineTo(6f, 2f); verticalLineTo(22f); lineTo(7.5f, 20.5f)
        lineTo(9f, 22f); lineTo(10.5f, 20.5f); lineTo(12f, 22f); lineTo(13.5f, 20.5f)
        lineTo(15f, 22f); lineTo(16.5f, 20.5f); lineTo(18f, 22f); lineTo(19.5f, 20.5f)
        lineTo(21f, 22f); verticalLineTo(2f); close()
        moveTo(17f, 15f); horizontalLineTo(9f); verticalLineTo(13f); horizontalLineTo(17f); close()
        moveTo(17f, 11f); horizontalLineTo(9f); verticalLineTo(9f); horizontalLineTo(17f); close()
      }
    }
  }

  val MedicalServices: ImageVector by lazy {
    vector("MedicalServices") {
      path(fill = fill) {
        moveTo(20f, 6f); horizontalLineTo(16f); verticalLineTo(4f)
        curveTo(16f, 2.9f, 15.1f, 2f, 14f, 2f); horizontalLineTo(10f)
        curveTo(8.9f, 2f, 8f, 2.9f, 8f, 4f); verticalLineTo(6f); horizontalLineTo(4f)
        curveTo(2.9f, 6f, 2f, 6.9f, 2f, 8f); verticalLineTo(20f)
        curveTo(2f, 21.1f, 2.9f, 22f, 4f, 22f); horizontalLineTo(20f)
        curveTo(21.1f, 22f, 22f, 21.1f, 22f, 20f); verticalLineTo(8f)
        curveTo(22f, 6.9f, 21.1f, 6f, 20f, 6f); close()
        moveTo(10f, 4f); horizontalLineTo(14f); verticalLineTo(6f); horizontalLineTo(10f); close()
        moveTo(16f, 15f); horizontalLineTo(13f); verticalLineTo(18f); horizontalLineTo(11f)
        verticalLineTo(15f); horizontalLineTo(8f); verticalLineTo(13f); horizontalLineTo(11f)
        verticalLineTo(10f); horizontalLineTo(13f); verticalLineTo(13f); horizontalLineTo(16f); close()
      }
    }
  }

  val Savings: ImageVector by lazy {
    vector("Savings") {
      path(fill = fill) {
        moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
        curveTo(2f, 17.52f, 6.48f, 22f, 12f, 22f)
        curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f)
        curveTo(22f, 6.48f, 17.52f, 2f, 12f, 2f); close()
        moveTo(12f, 6f); lineTo(16f, 11f); horizontalLineTo(13.5f); verticalLineTo(17f)
        horizontalLineTo(10.5f); verticalLineTo(11f); horizontalLineTo(8f); close()
      }
    }
  }

  val Payments: ImageVector by lazy {
    vector("Payments") {
      path(fill = fill) {
        moveTo(21f, 4f); horizontalLineTo(3f); curveTo(1.89f, 4f, 1f, 4.89f, 1f, 6f)
        verticalLineTo(18f); curveTo(1f, 19.11f, 1.89f, 20f, 3f, 20f); horizontalLineTo(21f)
        curveTo(22.11f, 20f, 23f, 19.11f, 23f, 18f); verticalLineTo(6f)
        curveTo(23f, 4.89f, 22.11f, 4f, 21f, 4f); close()
        moveTo(12f, 15f); curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
        curveTo(9f, 10.34f, 10.34f, 9f, 12f, 9f)
        curveTo(13.66f, 9f, 15f, 10.34f, 15f, 12f)
        curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f); close()
      }
    }
  }

  val Label: ImageVector by lazy {
    vector("Label") {
      path(fill = fill) {
        moveTo(17.63f, 5.84f); curveTo(17.27f, 5.33f, 16.67f, 5f, 16f, 5f); lineTo(5f, 5.01f)
        curveTo(3.9f, 5.01f, 3f, 5.9f, 3f, 7f); verticalLineTo(17f)
        curveTo(3f, 18.1f, 3.9f, 18.99f, 5f, 18.99f); lineTo(16f, 19f)
        curveTo(16.67f, 19f, 17.27f, 18.67f, 17.63f, 18.16f); lineTo(22f, 12f); close()
      }
    }
  }
}
