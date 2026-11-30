package com.example.metziun;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;

public class MainActivity extends AppCompatActivity {

    // הטלפון של מזכירות בית הספר. להחליף במספר אמיתי
    public static final String OFFICE_PHONE = "0501234567";

    private ImageView ivLatest;
    private TextView tvCount;
    private TextView tvLatest;
    private Button btnNavigate;
    private Button btnShare;

    // Intent מפורש + תוצאה (שלב 1). מסך הדיווח מחזיר את פרטי המציאה
    private final ActivityResultLauncher<Intent> reportLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    FoundItem item = new FoundItem(
                            data.getStringExtra(ReportActivity.EXTRA_TITLE),
                            data.getStringExtra(ReportActivity.EXTRA_LOCATION),
                            data.getStringExtra(ReportActivity.EXTRA_PHONE));
                    // שלב 2, TODO 8ב: לקרוא את התמונה מהפתק ולשמור אותה ב-item:
                    //   IntentCompat.getParcelableExtra(data, ReportActivity.EXTRA_PHOTO, Bitmap.class)
                    //   (יכול להיות null אם דיווחו בלי תמונה) ואז item.setPhoto
                    ItemRepository.add(item);
                    refresh();
                    Toast.makeText(this, "הדיווח נוסף", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "הדיווח בוטל", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        ivLatest = findViewById(R.id.ivLatest);
        tvCount = findViewById(R.id.tvCount);
        tvLatest = findViewById(R.id.tvLatest);
        btnNavigate = findViewById(R.id.btnNavigate);
        btnShare = findViewById(R.id.btnShare);
        Button btnReport = findViewById(R.id.btnReport);
        Button btnCallOffice = findViewById(R.id.btnCallOffice);

        btnReport.setOnClickListener(v -> reportLauncher.launch(new Intent(this, ReportActivity.class)));

        // Intents מרומזים, דרך IntentHelper
        btnCallOffice.setOnClickListener(v -> IntentHelper.dial(this, OFFICE_PHONE));
        btnNavigate.setOnClickListener(v -> {
            FoundItem latest = ItemRepository.getLatest();
            if (latest != null) {
                IntentHelper.navigate(this, latest.getLocation());
            }
        });
        btnShare.setOnClickListener(v -> {
            FoundItem latest = ItemRepository.getLatest();
            if (latest != null) {
                IntentHelper.share(this, latest.toShareText());
            }
        });

        refresh();
    }

    // מציגים את המצב הנוכחי. מקרה קצה: עוד אין דיווחים
    private void refresh() {
        FoundItem latest = ItemRepository.getLatest();
        tvCount.setText("דווחו " + ItemRepository.size() + " מציאות");
        if (latest == null) {
            tvLatest.setText("עוד אין דיווחים. מצאתם משהו? דווחו!");
            ivLatest.setImageResource(android.R.drawable.ic_menu_camera);
            btnNavigate.setEnabled(false);
            btnShare.setEnabled(false);
        } else {
            tvLatest.setText("האחרון: " + latest.getTitle() + "\n" + latest.getLocation() + " · " + latest.getTimeText());
            if (latest.getPhoto() != null) {
                ivLatest.setImageBitmap(latest.getPhoto());
            } else {
                ivLatest.setImageResource(android.R.drawable.ic_menu_camera);
            }
            btnNavigate.setEnabled(true);
            btnShare.setEnabled(true);
        }
    }
}
