package com.bignerdranch.criminal_intent

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.AppCompatButton
import androidx.appcompat.widget.AppCompatImageButton
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class CrimeFragment : Fragment() {

    private lateinit var currentCrime: Crime
    private lateinit var etTitle: EditText
    private lateinit var btnDate: AppCompatButton
    private lateinit var cbSolved: CheckBox
    private lateinit var spCategory: Spinner
    private lateinit var btnSuspect: AppCompatButton
    private lateinit var imgPhoto: ImageView

    private val categoryList = arrayOf(
        "Административные (А-И / A-I)",
        "Уголовные (К-С / J-R)",
        "Дисциплинарные (Т-Я / S-Z)"
    )

    private val pickContactLauncher = registerForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        uri?.let { loadContactData(it) }
    }

    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) pickContactLauncher.launch(null)
    }

    private val takePhotoLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let { savePhotoToStorage(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val crimeId = arguments?.getString("crime_id")
        currentCrime = if (crimeId != null) {
            CrimeLab.getById(UUID.fromString(crimeId)) ?: Crime()
        } else {
            Crime()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_crime, container, false)

        etTitle = view.findViewById(R.id.crime_title)
        btnDate = view.findViewById(R.id.crime_date)
        cbSolved = view.findViewById(R.id.crime_solved)
        spCategory = view.findViewById(R.id.crime_category)
        btnSuspect = view.findViewById(R.id.crime_suspect)
        imgPhoto = view.findViewById(R.id.crime_photo)
        val btnCamera = view.findViewById<AppCompatImageButton>(R.id.crime_camera)
        val btnCall = view.findViewById<AppCompatButton>(R.id.crime_call)
        val btnReport = view.findViewById<AppCompatButton>(R.id.crime_report)
        val btnShowInfo = view.findViewById<AppCompatButton>(R.id.crime_show_info)

        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, categoryList)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spCategory.adapter = adapter

        etTitle.setText(currentCrime.title)
        cbSolved.isChecked = currentCrime.isSolved

        val catIndex = categoryList.indexOf(currentCrime.category)
        if (catIndex >= 0) spCategory.setSelection(catIndex)

        if (currentCrime.suspect.isNotEmpty()) {
            btnSuspect.text = currentCrime.suspect
        }

        etTitle.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentCrime.title = s.toString()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        cbSolved.setOnCheckedChangeListener { _, isChecked ->
            currentCrime.isSolved = isChecked
        }

        spCategory.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, v: View?, position: Int, id: Long) {
                currentCrime.category = categoryList[position]
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        btnDate.setOnClickListener {
            val calendar = Calendar.getInstance()
            calendar.time = currentCrime.date
            DatePickerDialog(requireContext(), { _, year, month, day ->
                calendar.set(year, month, day)
                currentCrime.date = calendar.time
                updateDateText()
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }

        btnCamera.setOnClickListener {
            takePhotoLauncher.launch(null)
        }

        btnSuspect.setOnClickListener {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                pickContactLauncher.launch(null)
            } else {
                requestPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
        }

        btnCall.setOnClickListener {
            if (currentCrime.suspectPhone.isBlank()) {
                Toast.makeText(context, "Нет номера телефона", Toast.LENGTH_SHORT).show()
            } else {
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${currentCrime.suspectPhone}")))
            }
        }

        btnReport.setOnClickListener {
            val reportText = "Преступление: ${currentCrime.title}\nКатегория: ${currentCrime.category}\n" +
                    "Подозреваемый: ${currentCrime.suspect} (${currentCrime.suspectPhone})\n" +
                    "Статус: ${if (currentCrime.isSolved) "Раскрыто" else "Не раскрыто"}"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, reportText)
            }
            startActivity(Intent.createChooser(intent, "Отправить отчет"))
        }

        btnShowInfo.setOnClickListener {
            if (validateCategoryLetter()) {
                CrimeLab.save(currentCrime)
                (activity as? MainActivity)?.openHistory()
            }
        }

        updateDateText()
        updatePhotoView()

        return view
    }

    private fun validateCategoryLetter(): Boolean {
        if (currentCrime.suspect.isBlank()) return true
        val firstChar = currentCrime.suspect.first().uppercaseChar()

        val isValid = when (currentCrime.category) {
            categoryList[0] -> firstChar in 'А'..'И' || firstChar in 'A'..'I'
            categoryList[1] -> firstChar in 'К'..'С' || firstChar in 'J'..'R'
            categoryList[2] -> firstChar in 'Т'..'Я' || firstChar in 'S'..'Z'
            else -> false
        }

        if (!isValid) {
            Toast.makeText(context, "Фамилия не подходит под категорию!", Toast.LENGTH_LONG).show()
        }
        return isValid
    }

    private fun loadContactData(uri: Uri) {
        requireActivity().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val contactId = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID))
                val name = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME))
                currentCrime.suspect = name
                btnSuspect.text = name

                requireActivity().contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI, null,
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                    arrayOf(contactId), null
                )?.use { phoneCursor ->
                    if (phoneCursor.moveToFirst()) {
                        currentCrime.suspectPhone = phoneCursor.getString(phoneCursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
                    }
                }
            }
        }
    }

    private fun savePhotoToStorage(bitmap: Bitmap) {
        val file = File(requireContext().filesDir, "photo_${currentCrime.id}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        imgPhoto.setImageBitmap(bitmap)
    }

    private fun updatePhotoView() {
        val file = File(requireContext().filesDir, "photo_${currentCrime.id}.jpg")
        if (file.exists()) {
            imgPhoto.setImageBitmap(BitmapFactory.decodeFile(file.path))
        }
    }

    private fun updateDateText() {
        btnDate.text = SimpleDateFormat("EEE, MMM dd", Locale.getDefault()).format(currentCrime.date)
    }
}