package com.example.scadenzesupermercato

import android.app.DatePickerDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private val REQUEST_IMAGE_CAPTURE = 1
    private var productImage: Bitmap? = null
    private lateinit var expirationDate: Calendar
    private lateinit var imageView: ImageView
    private lateinit var dateEditText: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        imageView = findViewById(R.id.imageView)
        dateEditText = findViewById(R.id.dateEditText)

        val photoButton: Button = findViewById(R.id.takePhotoButton)
        val saveButton: Button = findViewById(R.id.saveButton)

        expirationDate = Calendar.getInstance()

        photoButton.setOnClickListener {
            val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
            if (takePictureIntent.resolveActivity(packageManager) != null) {
                startActivityForResult(takePictureIntent, REQUEST_IMAGE_CAPTURE)
            }
        }

        dateEditText.setOnClickListener {
            val c = Calendar.getInstance()
            val dpd = DatePickerDialog(this, { _, year, month, day ->
                expirationDate.set(year, month, day)
                dateEditText.setText(SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(expirationDate.time))
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
            dpd.show()
        }

        saveButton.setOnClickListener {
            saveProduct()
        }

        createNotificationChannel()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_IMAGE_CAPTURE && resultCode == RESULT_OK) {
            val imageBitmap = data?.extras?.get("data") as Bitmap
            productImage = imageBitmap
            imageView.setImageBitmap(imageBitmap)
        }
    }

    private fun saveProduct() {
        productImage?.let {
            val imagesDir = File(getExternalFilesDir(null), "prodotti")
            if (!imagesDir.exists()) imagesDir.mkdirs()
            val file = File(imagesDir, "prodotto_${System.currentTimeMillis()}.jpg")
            val out = FileOutputStream(file)
            it.compress(Bitmap.CompressFormat.JPEG, 90, out)
            out.flush()
            out.close()
        }
        scheduleNotification()
    }

    private fun scheduleNotification() {
        val diff = expirationDate.timeInMillis - System.currentTimeMillis()
        val tenDaysMillis = 10 * 24 * 60 * 60 * 1000L
        if (diff <= tenDaysMillis) {
            showNotification()
        }
    }

    private fun showNotification() {
        val builder = NotificationCompat.Builder(this, "scadenze_channel")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Prodotto in scadenza")
            .setContentText("Un prodotto scade tra meno di 10 giorni!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        with(NotificationManagerCompat.from(this)) {
            notify(1, builder.build())
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Scadenze Channel"
            val descriptionText = "Notifiche per prodotti in scadenza"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel("scadenze_channel", name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}
