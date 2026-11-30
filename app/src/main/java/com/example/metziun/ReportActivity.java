package com.example.metziun;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.os.BundleCompat;

public class ReportActivity extends AppCompatActivity {

    // המפתחות של הפתק. static final = const ב-C#
    public static final String EXTRA_TITLE = "title";
    public static final String EXTRA_LOCATION = "location";
    public static final String EXTRA_PHONE = "phone";
    public static final String EXTRA_PHOTO = "photo";

    private EditText etTitle;
    private EditText etLocation;
    private EditText etPhone;
    private ImageView ivPhoto;
    private TextView tvPhotoStatus;
    private Button btnPhoto;
    private Button btnSettings;

    private Bitmap photo;

    // שלב 2, TODO 2: תשובת המשתמש לבקשת ההרשאה
    private final ActivityResultLauncher<String> requestCamera =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                // אישר -> goodToGo. סירב -> onCameraDenied
            });

    // שלב 2, TODO 3: התמונה מהמצלמה, או null אם המשתמש ביטל
    private final ActivityResultLauncher<Void> takePhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                // לא null -> לשמור ב-photo, להציג ב-ivPhoto, ולכתוב ב-tvPhotoStatus "התמונה נוספה"
                // null -> Toast "הצילום בוטל"
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        etTitle = findViewById(R.id.etTitle);
        etLocation = findViewById(R.id.etLocation);
        etPhone = findViewById(R.id.etPhone);
        ivPhoto = findViewById(R.id.ivPhoto);
        tvPhotoStatus = findViewById(R.id.tvPhotoStatus);
        btnPhoto = findViewById(R.id.btnPhoto);
        btnSettings = findViewById(R.id.btnSettings);
        Button btnSave = findViewById(R.id.btnSave);
        Button btnCancel = findViewById(R.id.btnCancel);

        // מקרה קצה: מכשיר בלי מצלמה. הדיווח עדיין אפשרי, רק בלי תמונה
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            btnPhoto.setEnabled(false);
            tvPhotoStatus.setText("אין מצלמה במכשיר. אפשר לדווח בלי תמונה");
        }

        // שלב 2, TODO 7: סיבוב מסך בונה את המסך מחדש. מחזירים את התמונה ששמרנו
        //   אם savedInstanceState לא null: BundleCompat.getParcelable(savedInstanceState, EXTRA_PHOTO, Bitmap.class)
        //   ואם התמונה לא null, להציג אותה ב-ivPhoto

        btnPhoto.setOnClickListener(v -> checkAndRequestCamera());
        btnSettings.setOnClickListener(v -> openAppSettings());
        btnSave.setOnClickListener(v -> save());
        btnCancel.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });
    }

    // שלב 2, TODO 4: יש הרשאה? צלם. אחרי סירוב אחד? הסבר קודם. אחרת? בקש
    private void checkAndRequestCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
            goodToGo();
        else if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA))
            showRationale();
        else {
            requestCamera.launch(Manifest.permission.CAMERA);
        }
        //   ContextCompat.checkSelfPermission(...) == PackageManager.PERMISSION_GRANTED -> goodToGo
        //   אחרת, shouldShowRequestPermissionRationale(...) -> showRationale
        //   אחרת -> requestCamera.launch(Manifest.permission.CAMERA)
    }

    private void showRationale() {
        new AlertDialog.Builder(this)
                .setTitle("למה צריך מצלמה?")
                .setMessage("תמונה עוזרת לבעלים לזהות את הפריט שלו")
                .setPositiveButton("הבנתי", (d, which) -> requestCamera.launch(Manifest.permission.CAMERA))
                .setNegativeButton("לא עכשיו", null)
                .show();
    }

    private void goodToGo() {
        btnSettings.setVisibility(View.GONE);
        try {
            takePhoto.launch(null);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "אין במכשיר אפליקציית מצלמה", Toast.LENGTH_SHORT).show();
        }
    }

    // שלב 2, TODO 5: סירוב רגיל או חסימה
    private void onCameraDenied() {
        //   rationale true -> סירוב רגיל: להסביר ב-tvPhotoStatus שאפשר לדווח גם בלי תמונה
        //   אחרת -> חסום: להסביר, ולהציג את btnSettings (View.VISIBLE)
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", getPackageName(), null));
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "פתחו ידנית: הגדרות > אפליקציות > מציאון", Toast.LENGTH_LONG).show();
        }
    }

    // שלב 2, TODO 6: חוזרים מההגדרות
    @Override
    protected void onResume() {
        super.onResume();
        //   btnSettings מוצג וההרשאה כבר אושרה -> להסתיר אותו ולכתוב שאפשר לצלם
    }

    private void save() {
        String title = etTitle.getText().toString().trim();
        String location = etLocation.getText().toString().trim();
        String phone = etPhone.getText().toString().trim().replace("-", "");

        if (title.isEmpty()) {
            etTitle.setError("מה מצאתם?");
            return;
        }
        if (location.isEmpty()) {
            etLocation.setError("איפה מצאתם?");
            return;
        }
        // הטלפון לא חובה. אם כתבו, הוא חייב להיות מספר ישראלי: 0 ואחריו 8 או 9 ספרות
        if (!phone.isEmpty() && !phone.matches("0\\d{8,9}")) {
            etPhone.setError("מספר לא תקין, למשל 0501234567");
            return;
        }

        Intent data = new Intent();
        data.putExtra(EXTRA_TITLE, title);
        data.putExtra(EXTRA_LOCATION, location);
        data.putExtra(EXTRA_PHONE, phone);
        // שלב 2, TODO 8א: Bitmap הוא Parcelable ולכן נכנס לפתק.
        // מותר רק לתמונה קטנה (TakePicturePreview). תמונה גדולה תקריס: TransactionTooLargeException
        //   אם photo לא null -> data.putExtra(EXTRA_PHOTO, photo)
        setResult(RESULT_OK, data);
        finish();
    }

    // שלב 2, TODO 7: שומרים את התמונה לפני סיבוב מסך
    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        //   outState.putParcelable(EXTRA_PHOTO, photo)
    }
}
