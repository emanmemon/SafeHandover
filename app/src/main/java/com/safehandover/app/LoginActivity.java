package com.safehandover.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.safehandover.app.util.Fb;
import com.safehandover.app.util.Nav;

public class LoginActivity extends AppCompatActivity {
    private EditText etEmail, etPass;
    private ProgressBar pb;
    private Button btn;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_login);
        etEmail = findViewById(R.id.etEmail);
        etPass = findViewById(R.id.etPass);
        pb = findViewById(R.id.pb);
        btn = findViewById(R.id.btnLogin);

        btn.setOnClickListener(v -> login());
        findViewById(R.id.tvRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        findViewById(R.id.tvForgot).setOnClickListener(v -> {
            String e = etEmail.getText().toString().trim();
            if (e.isEmpty()) {
                toast("Enter your email first.");
                return;
            }
            Fb.auth().sendPasswordResetEmail(e)
                    .addOnSuccessListener(x -> toast("Password reset link sent to your email."))
                    .addOnFailureListener(ex -> toast(ex.getMessage()));
        });
    }

    private void login() {
        String e = etEmail.getText().toString().trim();
        String p = etPass.getText().toString();
        if (e.isEmpty() || p.isEmpty()) {
            toast("Enter email and password.");
            return;
        }
        pb.setVisibility(View.VISIBLE);
        btn.setEnabled(false);
        Fb.auth().signInWithEmailAndPassword(e, p)
                .addOnSuccessListener(r -> Nav.goHome(this))
                .addOnFailureListener(ex -> {
                    pb.setVisibility(View.GONE);
                    btn.setEnabled(true);
                    toast(ex.getMessage());
                });
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }
}
