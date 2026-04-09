import java.io.{BufferedReader, File, InputStreamReader}
import java.net.{HttpURLConnection, URL, URLEncoder}
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.stream.Collectors
import scala.io.StdIn
import scala.util.{Failure, Success, Try}

/**
 * Represents the statistical data extracted from a processed image.
 *
 * @param red The count of predominantly red pixels.
 * @param green The count of predominantly green pixels.
 * @param blue The count of predominantly blue pixels.
 */
case class ColorCounts(red: Int, green: Int, blue: Int)

/**
 * Data Transfer Object (DTO) for uploading image metrics to the cloud backend.
 */
case class ImageUpload(
    filename: String,
    redPixels: Int,
    greenPixels: Int,
    bluePixels: Int,
    username: String
) {
  val timestamp: String = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss"))
}

/**
 * CloudUploader is responsible for network communications and uploading statistics
 * to the remote Azure Flask application. This achieves the Single Responsibility Principle.
 */
object CloudUploader {

  /**
   * Sends the image metrics via HTTP POST to the backend database API.
   *
   * @param url The target Azure Web App URL.
   * @param image The ImageUpload payload containing pixel statistics.
   * @return A Try containing the HTTP response text if successful.
   */
  def sendImageUploadRequest(url: String, image: ImageUpload): Try[String] = {
    Try {
      val connection = new URL(url).openConnection().asInstanceOf[HttpURLConnection]
      connection.setRequestMethod("POST")
      connection.setDoOutput(true)
      connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")

      val postData = s"filename=${URLEncoder.encode(image.filename, "UTF-8")}" +
        s"&redPixels=${image.redPixels}" +
        s"&greenPixels=${image.greenPixels}" +
        s"&bluePixels=${image.bluePixels}" +
        s"&timestamp=${URLEncoder.encode(image.timestamp, "UTF-8")}" +
        s"&username=${URLEncoder.encode(image.username, "UTF-8")}"

      val postDataBytes = postData.getBytes("UTF-8")
      connection.setRequestProperty("Content-Length", postDataBytes.length.toString)

      val outputStream = connection.getOutputStream
      outputStream.write(postDataBytes)
      outputStream.close()

      val responseCode = connection.getResponseCode
      val response = responseCode match {
        case 302 =>
          val location = connection.getHeaderField("Location")
          if (location.contains("/")) {
            "Successfully redirected to index"
          } else {
            s"Unexpected redirect to: $location"
          }
        case code =>
          val stream = if (code >= 400) connection.getErrorStream else connection.getInputStream
          val reader = new BufferedReader(new InputStreamReader(stream))
          val responseBody = reader.lines().collect(Collectors.joining())
          reader.close()
          s"Status $code: $responseBody"
      }

      connection.disconnect()
      response
    }
  }

  /**
   * Prompts the user for a username and triggers the request to the Cloud backend.
   *
   * @param filename The name of the file being processed.
   * @param colorCounts The extracted RGB statistics.
   */
  def uploadToCloud(filename: String, colorCounts: ColorCounts): Unit = {
    println("Enter username: ")
    val username = StdIn.readLine().trim
    if (username.isEmpty) {
      println("Username cannot be empty. Aborting upload.")
      return
    }

    val imageUpload = ImageUpload(
      filename = new File(filename).getName,
      redPixels = colorCounts.red,
      greenPixels = colorCounts.green,
      bluePixels = colorCounts.blue,
      username = username
    )

    // The Azure URL of our cloud component backend that captures these stats.
    val targetUrl = "https://msdocs-python-postgres-as-ftd0egdshjf5aab9.canadacentral-01.azurewebsites.net/add_imageUpload"

    sendImageUploadRequest(targetUrl, imageUpload) match {
      case Success(response) =>
        println(s"Data uploaded successfully: $response")
      case Failure(e) =>
        println(s"Error uploading data to cloud: ${e.getMessage}")
    }
  }
}
