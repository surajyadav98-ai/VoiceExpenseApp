package com.example.voiceexpenseapp;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    int totalExpense = 0;
    private static final int REQUEST_CODE_SPEECH_INPUT = 100;
    Button btnSpeak;
    Button btnViewHistory;
    TextView txtExpense;
    //Button btnViewHistory;
    ArrayList<String> expenseHistory = new ArrayList<>();

    HashMap<String, Integer> categoryTotals = new HashMap<>();

    private static final String CHANNEL_ID = "expense_channel";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnSpeak = findViewById(R.id.btnSpeak);
        txtExpense = findViewById(R.id.txtExpense);

        createNotificationChannel();

        // Mic permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }

        btnSpeak.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                startVoiceInput();
            }
        });
    }

    private void startVoiceInput() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your expense");

        try {
            startActivityForResult(intent, REQUEST_CODE_SPEECH_INPUT);
        } catch (Exception e) {
            Toast.makeText(this, "Speech not supported", Toast.LENGTH_SHORT).show();
        }
    }

    // Voice Result
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_CODE_SPEECH_INPUT) {
            if (resultCode == RESULT_OK && data != null) {
                ArrayList<String> resultText = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                if (resultText != null && !resultText.isEmpty()) {
                    String spokenText = resultText.get(0);
                    txtExpense.setText("You said: " + spokenText);

                    // Number nikalo
                    String numberOnly = spokenText.replaceAll("[^0-9]", "");

                    if (!numberOnly.isEmpty()) {
                        int amount = Integer.parseInt(numberOnly);
                        expenseHistory.add(numberOnly);

                        // Category detect karo
                        String category = detectCategory(spokenText);

                        // Category total update karo
                        addExpenseToCategory(category, amount);

                        // Notification dikhao
                        showMaxExpenseNotification();

                    } else {
                        Toast.makeText(this, "No number found in speech.", Toast.LENGTH_SHORT).show();
                    }
                }
            }
        }
    }


    // Category detection
    private String detectCategory(String text) {
        text = text.toLowerCase();
        if (text.contains("food")) return "Food";
        else if (text.contains("recharge")) return "Recharge";
        else if (text.contains("shopping")) return "Shopping";
        else if (text.contains("travel")) return "Travel";
        else return "Other";
    }

    // Add to category total
    private void addExpenseToCategory(String category, int amount) {
        int currentTotal = categoryTotals.containsKey(category) ? categoryTotals.get(category) : 0;
        categoryTotals.put(category, currentTotal + amount);
    }

    // Max category notification
    private void showMaxExpenseNotification() {
        String maxCategory = "";
        int maxAmount = 0;

        for (Map.Entry<String, Integer> entry : categoryTotals.entrySet()) {
            if (entry.getValue() > maxAmount) {
                maxAmount = entry.getValue();
                maxCategory = entry.getKey();
            }
        }

        if (!maxCategory.isEmpty()) {
            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle("Expense Summary")
                    .setContentText("Max expense in " + maxCategory + ": ₹" + maxAmount)
                    .setPriority(NotificationCompat.PRIORITY_HIGH);

            NotificationManagerCompat notificationManager = NotificationManagerCompat.from(this);
            notificationManager.notify(101, builder.build());
        }
    }

    // Notification channel
    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "Expense Channel";
            String description = "Shows max expense category";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
    }

    // Mic permission result
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1) {
            if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Mic Permission Granted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Mic Permission Denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
