import java.io.{File, FileInputStream, FileOutputStream}
import java.nio.{ByteBuffer, ByteOrder}
import scala.io.StdIn

/**
 * Represents a single RGB pixel.
 */
case class Pixel(r: Int, g: Int, b: Int)

/**
 * Standard BMP File Header representation.
 * @param bfType      File type (usually 0x4D42 'BM' for BMP)
 * @param bfSize      Total size of the file in bytes
 * @param bfReserved1 Reserved, usually 0
 * @param bfReserved2 Reserved, usually 0
 * @param bfOffBits   Offset to the start of the pixel data
 */
case class BMPFileHeader(
    bfType: Short,
    bfSize: Int,
    bfReserved1: Short,
    bfReserved2: Short,
    bfOffBits: Int
)

/**
 * Standard BMP Information Header representation.
 */
case class BMPInfoHeader(
    biSize: Int,
    biWidth: Int,
    biHeight: Int,
    biPlanes: Short,
    biBitCount: Short,
    biCompression: Int,
    biSizeImage: Int,
    biXPelsPerMeter: Int,
    biYPelsPerMeter: Int,
    biClrUsed: Int,
    biClrImportant: Int
)

/**
 * Core application object holding the pure logic for image processing
 * and the main application loop.
 */
object ImageProcessorApp {

  // ===========================================================================
  // Functional List Utilities (Recursion applied)
  // ===========================================================================

  @scala.annotation.tailrec
  def appendLists[A](list1: List[A], list2: List[A], acc: List[A] = List.empty[A]): List[A] = list1 match {
    case Nil => appendReverse(acc, list2)
    case head :: tail => appendLists(tail, list2, head :: acc)
  }

  @scala.annotation.tailrec
  def reverseList[A](list: List[A], acc: List[A] = List.empty[A]): List[A] = list match {
    case Nil => acc
    case head :: tail => reverseList(tail, head :: acc)
  }

  @scala.annotation.tailrec
  def appendReverse[A](revList: List[A], toList: List[A]): List[A] = revList match {
    case Nil => toList
    case head :: tail => appendReverse(tail, head :: toList)
  }

  @scala.annotation.tailrec
  def takeElements[A](list: List[A], n: Int, acc: List[A] = List.empty[A]): List[A] = {
    if (n <= 0 || list == Nil) reverseList(acc)
    else takeElements(list.tail, n - 1, list.head :: acc)
  }

  @scala.annotation.tailrec
  def dropElements[A](list: List[A], n: Int): List[A] = {
    if (n <= 0 || list == Nil) list
    else dropElements(list.tail, n - 1)
  }

  // ===========================================================================
  // BMP I/O
  // ===========================================================================

  /**
   * Reads a BMP file into a 1D list of Pixels.
   *
   * @param filename Path to the BMP file.
   * @return A tuple of (PixelList, Width, Height)
   */
  def readBMP(filename: String): (List[Pixel], Int, Int) = {
    val file = new FileInputStream(new File(filename))
    val bytes = file.readAllBytes()
    file.close()

    // BMP files are generally encoded in Little Endian format
    val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val bfType = buffer.getShort
    if (bfType != 0x4D42) throw new IllegalArgumentException("Not a valid BMP file")

    val fileHeader = BMPFileHeader(bfType, buffer.getInt, buffer.getShort, buffer.getShort, buffer.getInt)
    val infoHeader = BMPInfoHeader(
      buffer.getInt, buffer.getInt, buffer.getInt, buffer.getShort, buffer.getShort,
      buffer.getInt, buffer.getInt, buffer.getInt, buffer.getInt, buffer.getInt, buffer.getInt
    )

    buffer.position(fileHeader.bfOffBits)
    
    // BMP scanlines must be padded out to a multiple of 4 bytes
    val padding = (4 - (infoHeader.biWidth * 3) % 4) % 4

    @scala.annotation.tailrec
    def readPixels(acc: List[Pixel], y: Int): List[Pixel] = {
      if (y < 0) acc
      else {
        @scala.annotation.tailrec
        def readRow(rowAcc: List[Pixel], x: Int): List[Pixel] = {
          if (x <= 0) rowAcc
          else {
            val b = buffer.get & 0xFF
            val g = buffer.get & 0xFF
            val r = buffer.get & 0xFF
            readRow(Pixel(r, g, b) :: rowAcc, x - 1)
          }
        }
        val row = readRow(List.empty, infoHeader.biWidth)
        buffer.position(buffer.position() + padding)
        readPixels(appendLists(row, acc), y - 1)
      }
    }

    val pixels = readPixels(List.empty, infoHeader.biHeight - 1)
    (pixels, infoHeader.biWidth, infoHeader.biHeight)
  }

  /**
   * Writes a list of Pixels back into a valid BMP file.
   */
  def writeBMP(filename: String, pixels: List[Pixel], width: Int, height: Int): Unit = {
    val file = new FileOutputStream(new File(filename))
    val padding = (4 - (width * 3) % 4) % 4
    val buffer = ByteBuffer.allocate(54 + (width * 3 + padding) * height).order(ByteOrder.LITTLE_ENDIAN)

    // Write Headers
    buffer.putShort(0x4D42)
    buffer.putInt(54 + (width * 3 + padding) * height)
    buffer.putShort(0)
    buffer.putShort(0)
    buffer.putInt(54)
    buffer.putInt(40)
    buffer.putInt(width)
    buffer.putInt(height)
    buffer.putShort(1)
    buffer.putShort(24)
    buffer.putInt(0)
    buffer.putInt(width * height * 3)
    buffer.putInt(0)
    buffer.putInt(0)
    buffer.putInt(0)
    buffer.putInt(0)

    @scala.annotation.tailrec
    def writeRowPixels(row: List[Pixel], buf: ByteBuffer): Unit = row match {
      case Nil => ()
      case Pixel(r, g, b) :: tail =>
        buf.put(b.toByte)
        buf.put(g.toByte)
        buf.put(r.toByte)
        writeRowPixels(tail, buf)
    }

    @scala.annotation.tailrec
    def writePadding(n: Int, buf: ByteBuffer): Unit = {
      if (n <= 0) ()
      else {
        buf.put(0.toByte)
        writePadding(n - 1, buf)
      }
    }

    @scala.annotation.tailrec
    def writeRows(remaining: List[Pixel], rowsLeft: Int): Unit = {
      if (rowsLeft <= 0) ()
      else {
        val row = takeElements(remaining, width)
        writeRowPixels(row, buffer)
        writePadding(padding, buffer)
        writeRows(dropElements(remaining, width), rowsLeft - 1)
      }
    }

    writeRows(reverseList(pixels), height)
    buffer.flip()
    file.write(buffer.array())
    file.close()
  }

  // ===========================================================================
  // Image Transformations
  // ===========================================================================

  /**
   * Converts the given list of color pixels into a grayscale version.
   * Utilizes the standard NTSC formula for luminosity.
   */
  def toGrayscale(pixels: List[Pixel]): List[Pixel] = {
    @scala.annotation.tailrec
    def process(input: List[Pixel], acc: List[Pixel]): List[Pixel] = input match {
      case Nil => reverseList(acc)
      case Pixel(r, g, b) :: tail =>
        val gray = (0.299 * r + 0.587 * g + 0.114 * b).toInt
        process(tail, Pixel(gray, gray, gray) :: acc)
    }
    process(pixels, List.empty)
  }

  /**
   * Translates the image into a pixelated version.
   * 
   * @param pixels The flat list of pixels for the image.
   * @param width The image width.
   * @param height The image height.
   * @param pixelSize The side length of the pixelation blocks.
   * @return A new list of pixelated pixels.
   */
  def pixelate(pixels: List[Pixel], width: Int, height: Int, pixelSize: Int): List[Pixel] = {
    case class BlockInfo(x: Int, y: Int, pixels: List[Pixel])

    @scala.annotation.tailrec
    def assignBlocks(input: List[Pixel], x: Int, y: Int, acc: List[BlockInfo]): List[BlockInfo] = {
      input match {
        case Nil => reverseList(acc)
        case pixel :: tail =>
          val blockX = (x / pixelSize) * pixelSize
          val blockY = (y / pixelSize) * pixelSize
          val newAcc = acc match {
            case BlockInfo(bx, by, ps) :: rest if bx == blockX && by == blockY =>
              BlockInfo(bx, by, pixel :: ps) :: rest
            case _ => BlockInfo(blockX, blockY, List(pixel)) :: acc
          }
          val newX = x + 1
          val newY = if (newX >= width) y + 1 else y
          assignBlocks(tail, newX % width, newY, newAcc)
      }
    }

    def averagePixel(blockPixels: List[Pixel]): Pixel = {
      if (blockPixels.isEmpty) Pixel(0, 0, 0)
      else {
        val (rSum, gSum, bSum, count) = blockPixels.foldLeft((0, 0, 0, 0)) { case ((r, g, b, c), Pixel(pr, pg, pb)) =>
          (r + pr, g + pg, b + pb, c + 1)
        }
        Pixel(rSum / count, gSum / count, bSum / count)
      }
    }

    @scala.annotation.tailrec
    def generateOutput(y: Int, x: Int, blocks: List[BlockInfo], acc: List[Pixel]): List[Pixel] = {
      if (y >= height) reverseList(acc)
      else if (x >= width) generateOutput(y + 1, 0, blocks, acc)
      else {
        val blockX = (x / pixelSize) * pixelSize
        val blockY = (y / pixelSize) * pixelSize
        val pixel = blocks.find(b => b.x == blockX && b.y == blockY)
          .map(b => averagePixel(b.pixels))
          .getOrElse(Pixel(0, 0, 0))
        generateOutput(y, x + 1, blocks, pixel :: acc)
      }
    }

    val blocks = assignBlocks(pixels, 0, 0, List.empty)
    generateOutput(0, 0, blocks, List.empty)
  }

  /**
   * Filters the pixels based on predefined arbitrary RGB thresholds for primary colors.
   */
  def identifyColors(pixels: List[Pixel], width: Int, height: Int): (ColorCounts, List[Pixel], List[Pixel], List[Pixel]) = {
    val redThreshold = (100, 255)
    val greenThreshold = (30, 150, 50)
    val blueThreshold = (0, 200, 100)
    val gray = Pixel(200, 200, 200)

    @scala.annotation.tailrec
    def processPixels(input: List[Pixel], redImg: List[Pixel], greenImg: List[Pixel], blueImg: List[Pixel],
                      rCount: Int, gCount: Int, bCount: Int): (ColorCounts, List[Pixel], List[Pixel], List[Pixel]) = input match {
      case Nil => (ColorCounts(rCount, gCount, bCount), reverseList(redImg), reverseList(greenImg), reverseList(blueImg))
      case pixel :: tail =>
        val (newRCount, redPixel) =
          if (pixel.r >= redThreshold._1 && pixel.r <= redThreshold._2 && pixel.g < 150 && pixel.b < 150)
            (rCount + 1, pixel)
          else (rCount, gray)

        val (newGCount, greenPixel) =
          if (pixel.r > greenThreshold._1 && pixel.r <= greenThreshold._2 && pixel.g >= greenThreshold._3 && pixel.b < 75)
            (gCount + 1, pixel)
          else (gCount, gray)

        val (newBCount, bluePixel) =
          if (pixel.r >= blueThreshold._1 && pixel.r <= blueThreshold._2 && pixel.g < 250 && pixel.b >= blueThreshold._3)
            (bCount + 1, pixel)
          else (bCount, gray)

        processPixels(tail, redPixel :: redImg, greenPixel :: greenImg, bluePixel :: blueImg,
          newRCount, newGCount, newBCount)
    }

    processPixels(pixels, List.empty, List.empty, List.empty, 0, 0, 0)
  }

  // ===========================================================================
  // Application Entry Point
  // ===========================================================================

  def showMenu(): Unit = {
    println("\n=== Image Processing Menu ===")
    println("1. Convert to grayscale")
    println("2. Pixelate image")
    println("3. Identify colors")
    println("4. Upload data to Cloud")
    println("5. Exit")
    print("Select an option (1-5): ")
  }

  def main(args: Array[String]): Unit = {
    print("Enter the name of the BMP file to process (e.g., input.bmp): ")
    val inputFile = StdIn.readLine().trim
    if (inputFile.isEmpty) {
      println("No file name provided. Exiting...")
      return
    }

    val (originalPixels, width, height) = try {
      readBMP(inputFile)
    } catch {
      case e: Exception =>
        println(s"Error loading file '$inputFile': ${e.getMessage}")
        return
    }

    var lastColorCounts: Option[ColorCounts] = None

    @scala.annotation.tailrec
    def menuLoop(): Unit = {
      showMenu()
      val option = StdIn.readLine().trim.toIntOption.getOrElse(-1)

      val pixels = originalPixels
      option match {
        case 1 =>
          val grayPixels = toGrayscale(pixels)
          writeBMP("output_gray.bmp", grayPixels, width, height)
          println("Grayscale image saved as output_gray.bmp")
          menuLoop()

        case 2 =>
          print("Enter pixelation size (e.g., 5, 10, 20, larger = more distortion): ")
          val pixelSize = StdIn.readLine().trim.toIntOption.getOrElse(10).max(1)
          print("Pixelate on color (0) or grayscale (1) image? ")
          val useGray = StdIn.readLine().trim.toIntOption.getOrElse(0)

          println("Processing pixelation... Please wait.")
          val basePixels = if (useGray == 1) toGrayscale(pixels) else pixels
          val pixelated = pixelate(basePixels, width, height, pixelSize)
          writeBMP("output_pixelated.bmp", pixelated, width, height)
          println(s"Pixelated image saved as output_pixelated.bmp (size: $pixelSize)")
          menuLoop()

        case 3 =>
          val (counts, redImg, greenImg, blueImg) = identifyColors(pixels, width, height)
          lastColorCounts = Some(counts)
          writeBMP("output_red.bmp", redImg, width, height)
          writeBMP("output_green.bmp", greenImg, width, height)
          writeBMP("output_blue.bmp", blueImg, width, height)
          println("Pixels identified:")
          println(s" - Red: ${counts.red}")
          println(s" - Green: ${counts.green}")
          println(s" - Blue: ${counts.blue}")
          println("Images saved: output_red.bmp, output_green.bmp, output_blue.bmp")
          menuLoop()

        case 4 =>
          lastColorCounts match {
            case Some(counts) =>
              CloudUploader.uploadToCloud(inputFile, counts)
            case None =>
              println("No color data available. Please run 'Identify colors' first.")
          }
          menuLoop()

        case 5 =>
          println("Exiting...")

        case _ =>
          println("Invalid option. Please select 1-5.")
          menuLoop()
      }
    }

    try {
      println(s"Image '$inputFile' loaded successfully")
      menuLoop()
    } catch {
      case e: Exception =>
        println(s"Error: ${e.getMessage}")
        e.printStackTrace()
    }
  }
}
