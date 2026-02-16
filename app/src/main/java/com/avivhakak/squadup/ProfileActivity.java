package com.avivhakak.squadup;

import android.content.ContentResolver;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.MimeTypeMap;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.android.gms.tasks.Continuation;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.StorageTask;
import com.google.firebase.storage.UploadTask;
import de.hdodenhof.circleimageview.CircleImageView;
import java.util.HashMap;

public class ProfileActivity extends AppCompatActivity {

    private CircleImageView profile_image;
    private TextView username;
    private Button btn_change_image, btn_save_games;

    // רשימת הצ'קבוקסים המעודכנת
    private CheckBox check_lol, check_csgo, check_fifa, check_valorant, check_minecraft, check_fortnite, check_cod;

    private FirebaseUser fuser;
    private DatabaseReference reference;

    private StorageReference storageReference;
    private static final int IMAGE_REQUEST = 1;
    private Uri imageUri;
    private StorageTask<UploadTask.TaskSnapshot> uploadTask;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        // אתחול רכיבי הממשק
        profile_image = findViewById(R.id.profile_image);
        username = findViewById(R.id.username);
        btn_change_image = findViewById(R.id.btn_change_image);
        btn_save_games = findViewById(R.id.btn_save_games);

        check_lol = findViewById(R.id.check_lol);
        check_csgo = findViewById(R.id.check_csgo);
        check_fifa = findViewById(R.id.check_fifa);
        check_valorant = findViewById(R.id.check_valorant);
        check_minecraft = findViewById(R.id.check_minecraft);
        check_fortnite = findViewById(R.id.check_fortnite);
        check_cod = findViewById(R.id.check_cod);

        storageReference = FirebaseStorage.getInstance().getReference("uploads");
        fuser = FirebaseAuth.getInstance().getCurrentUser();

        if (fuser != null) {
            reference = FirebaseDatabase.getInstance().getReference("Users").child(fuser.getUid());

            reference.addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    User user = snapshot.getValue(User.class);
                    if (user != null && !isFinishing()) {
                        username.setText(user.getUsername());

                        // טעינת תמונה
                        if ("default".equals(user.getImageURL())) {
                            profile_image.setImageResource(R.mipmap.ic_launcher);
                        } else {
                            Glide.with(ProfileActivity.this).load(user.getImageURL()).into(profile_image);
                        }

                        // טעינת משחקים נבחרים
                        if (user.getGames() != null) {
                            String games = user.getGames();
                            check_lol.setChecked(games.contains("League of Legends"));
                            check_csgo.setChecked(games.contains("CS:GO"));
                            check_fifa.setChecked(games.contains("FIFA 26"));
                            check_valorant.setChecked(games.contains("Valorant"));
                            check_minecraft.setChecked(games.contains("Minecraft"));
                            check_fortnite.setChecked(games.contains("Fortnite"));
                            check_cod.setChecked(games.contains("Call of Duty"));
                        }
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {}
            });
        }

        btn_change_image.setOnClickListener(v -> openImage());
        btn_save_games.setOnClickListener(v -> saveGamePreferences());
    }

    private void openImage() {
        Intent intent = new Intent();
        intent.setType("image/*");
        intent.setAction(Intent.ACTION_GET_CONTENT);
        startActivityForResult(intent, IMAGE_REQUEST);
    }

    private String getFileExtension(Uri uri){
        ContentResolver contentResolver = getContentResolver();
        MimeTypeMap mimeTypeMap = MimeTypeMap.getSingleton();
        return mimeTypeMap.getExtensionFromMimeType(contentResolver.getType(uri));
    }

    private void uploadImage(){
        if (imageUri != null){
            final StorageReference fileReference = storageReference.child(System.currentTimeMillis()
                    +"."+getFileExtension(imageUri));

            uploadTask = fileReference.putFile(imageUri);
            uploadTask.continueWithTask(task -> {
                if (!task.isSuccessful()) throw task.getException();
                return fileReference.getDownloadUrl();
            }).addOnCompleteListener(task -> {
                if (task.isSuccessful()){
                    Uri downloadUri = task.getResult();
                    String mUri = downloadUri.toString();
                    HashMap<String, Object> map = new HashMap<>();
                    map.put("imageURL", mUri);
                    reference.updateChildren(map);
                }
            });
        }
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null){
            imageUri = data.getData();
            uploadImage();
        }
    }

    private void saveGamePreferences() {
        StringBuilder sb = new StringBuilder();
        if (check_lol.isChecked()) sb.append("League of Legends, ");
        if (check_csgo.isChecked()) sb.append("CS:GO, ");
        if (check_fifa.isChecked()) sb.append("FIFA 26, ");
        if (check_valorant.isChecked()) sb.append("Valorant, ");
        if (check_minecraft.isChecked()) sb.append("Minecraft, ");
        if (check_fortnite.isChecked()) sb.append("Fortnite, ");
        if (check_cod.isChecked()) sb.append("Call of Duty, ");

        String gamesString = sb.toString().trim();
        if (gamesString.endsWith(",")) {
            gamesString = gamesString.substring(0, gamesString.length() - 1);
        }

        reference.child("games").setValue(gamesString).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(ProfileActivity.this, "נשמר בהצלחה!", Toast.LENGTH_SHORT).show();
            }
        });
    }
}