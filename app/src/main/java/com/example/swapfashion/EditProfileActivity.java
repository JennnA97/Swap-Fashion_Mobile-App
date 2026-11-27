package com.example.swapfashion;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/** EDIT PROFILE: change your name, student number and bio. */
public class EditProfileActivity extends AppCompatActivity {

    private Repository repo;
    private EditText etName, etStudentNo, etBio;
    private TextView btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);
        Ui.applyInsets(this, R.id.editHeader, 0);
        repo = new Repository(this);

        etName = findViewById(R.id.etFullName);
        etStudentNo = findViewById(R.id.etStudentNo);
        etBio = findViewById(R.id.etBio);
        btnSave = findViewById(R.id.btnSaveProfile);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        repo.getMyProfile(Ui.ok(this, p -> {
            if (p == null) return;
            etName.setText(p.full_name != null ? p.full_name : "");
            etStudentNo.setText(p.student_no != null ? p.student_no : "");
            etBio.setText(p.bio != null ? p.bio : "");
        }));

        btnSave.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) { Ui.toast(this, "Please enter your name"); return; }
            btnSave.setEnabled(false);
            repo.updateMyProfile(name, etStudentNo.getText().toString().trim(),
                    etBio.getText().toString().trim(), new SupabaseClient.Callback<Void>() {
                        @Override public void onSuccess(Void r) {
                            Ui.toast(EditProfileActivity.this, "Profile saved");
                            finish();
                        }
                        @Override public void onError(String m) {
                            btnSave.setEnabled(true);
                            Ui.toast(EditProfileActivity.this, m);
                        }
                    });
        });
    }
}
