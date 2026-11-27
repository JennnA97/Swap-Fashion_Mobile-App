package com.example.swapfashion;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.Glide;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

/** ADD LISTING screen (converted from addListing.html). Uploads a photo and saves the item. */
public class AddListingActivity extends AppCompatActivity {

    private static final int MAX_BYTES = 5 * 1024 * 1024;           // 5 MB, as in the HTML

    private Repository repo;
    private SupabaseClient client;
    private Uri photoUri;
    private boolean allowSwap = true, allowBuy = false, allowBid = false;

    private EditText etName, etPrice, etDescription;
    private TextView tvCategoryPick, tvSizePick;
    private java.util.List<Models.Category> categories = Models.Category.defaults();
    private int catIndex = -1, sizeIndex = 0;
    private TextView btnSwap, btnBuy, btnBid, btnPost, tvUploadText;
    private View priceGroup, uploadPlaceholder;
    private ImageView imgPreview;

    private final String[] sizeLabels = {"Select", "XS", "S", "M", "L", "XL"};

    // Opens the phone gallery
    private final ActivityResultLauncher<String> pickImage =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                photoUri = uri;
                imgPreview.setVisibility(View.VISIBLE);
                uploadPlaceholder.setVisibility(View.GONE);
                Glide.with(this).load(uri).centerCrop().into(imgPreview);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_listing);
        Ui.applyInsets(this, R.id.addHeader, R.id.bottomNav);
        BottomNav.setup(this, BottomNav.ADD);
        repo = new Repository(this);
        client = SupabaseClient.get(this);

        etName = findViewById(R.id.etName);
        etPrice = findViewById(R.id.etPrice);
        etDescription = findViewById(R.id.etDescription);
        tvCategoryPick = findViewById(R.id.tvCategoryPick);
        tvSizePick = findViewById(R.id.tvSizePick);
        btnSwap = findViewById(R.id.btnTypeSwap);
        btnBuy = findViewById(R.id.btnTypeBuy);
        btnBid = findViewById(R.id.btnTypeBid);
        btnPost = findViewById(R.id.btnPost);
        priceGroup = findViewById(R.id.priceGroup);
        uploadPlaceholder = findViewById(R.id.uploadPlaceholder);
        imgPreview = findViewById(R.id.imgPreview);

        // Tap the field -> a list opens -> tap your choice. The category list is the admin's list.
        repo.getCategories(new SupabaseClient.Callback<java.util.List<Models.Category>>() {
            @Override public void onSuccess(java.util.List<Models.Category> list) { if (!list.isEmpty()) categories = new java.util.ArrayList<>(list); }
            @Override public void onError(String m) { }
        });
        tvCategoryPick.setOnClickListener(v -> {
            final String[] labels = new String[categories.size() + 1];
            for (int i = 0; i < categories.size(); i++) labels[i] = categories.get(i).label;
            labels[labels.length - 1] = "+ Add new category";
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Select a category")
                    .setItems(labels, (d, which) -> {
                        if (which == labels.length - 1) { askNewCategory(); return; }
                        catIndex = which;
                        tvCategoryPick.setText(labels[which]);
                    })
                    .show();
        });
        tvSizePick.setOnClickListener(v -> {
            final String[] sizes = java.util.Arrays.copyOfRange(sizeLabels, 1, sizeLabels.length);
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Select a size")
                    .setItems(sizes, (d, which) -> { sizeIndex = which + 1; tvSizePick.setText(sizes[which]); })
                    .show();
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.uploadBox).setOnClickListener(v -> pickImage.launch("image/*"));
        btnSwap.setOnClickListener(v -> toggleMode("swap"));
        btnBuy.setOnClickListener(v -> toggleMode("buy"));
        btnBid.setOnClickListener(v -> toggleMode("bid"));
        btnPost.setOnClickListener(v -> submitItem());
        renderModes();
    }

    // Swap / Buy / Bid can be picked in any mix, but at least one must stay on.
    private void toggleMode(String mode) {
        boolean sw = allowSwap, bu = allowBuy, bi = allowBid;
        if (mode.equals("swap")) sw = !sw;
        if (mode.equals("buy")) bu = !bu;
        if (mode.equals("bid")) bi = !bi;
        if (!sw && !bu && !bi) {
            Ui.toast(this, "Pick at least one: Swap, Buy or Bid");
            return;
        }
        allowSwap = sw; allowBuy = bu; allowBid = bi;
        renderModes();
    }

    private void renderModes() {
        style(btnSwap, allowSwap);
        style(btnBuy, allowBuy);
        style(btnBid, allowBid);
        priceGroup.setVisibility(allowBuy || allowBid ? View.VISIBLE : View.GONE);
    }

    private void style(TextView t, boolean on) {
        t.setBackgroundResource(on ? R.drawable.bg_toggle_active : R.drawable.bg_toggle_inactive);
        t.setTextColor(ContextCompat.getColor(this, on ? R.color.white : R.color.text_soft));
    }

    // submitItem() in app.js (now it really saves to Supabase)
    private void askNewCategory() {
        final android.widget.EditText box = new android.widget.EditText(this);
        box.setHint("e.g. Uniform");
        box.setSingleLine(true);
        box.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(30)});
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Add new category")
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Add", (d, w) -> repo.addCategory(box.getText().toString(),
                        Ui.ok(this, cat -> {
                            int found = -1;
                            for (int i = 0; i < categories.size(); i++)
                                if (categories.get(i).name.equals(cat.name)) found = i;
                            if (found < 0) { categories.add(cat); found = categories.size() - 1; }
                            catIndex = found;
                            tvCategoryPick.setText(categories.get(found).label);
                        })))
                .show();
    }

    private void submitItem() {
        final String name = etName.getText().toString().trim();
        final String desc = etDescription.getText().toString().trim();

        if (name.isEmpty()) { Ui.toast(this, "Please enter the item name"); return; }
        if (catIndex < 0) { Ui.toast(this, "Please select a category"); return; }
        if (sizeIndex == 0) { Ui.toast(this, "Please select a size"); return; }

        Double price = null;
        if (allowBuy || allowBid) {
            try {
                price = Double.parseDouble(etPrice.getText().toString().trim());
                if (price < 0) throw new NumberFormatException();
            } catch (NumberFormatException e) {
                Ui.toast(this, "Please enter a valid price");
                return;
            }
        }
        final Double finalPrice = price;
        final String category = categories.get(catIndex).name;
        final String size = sizeLabels[sizeIndex];

        btnPost.setEnabled(false);
        btnPost.setText("Posting...");

        if (photoUri == null) {
            save(name, category, size, finalPrice, desc, null, null, null);
            return;
        }

        // Read the photo in the background, then upload + save
        final Uri uri = photoUri;
        final String mime = getContentResolver().getType(uri) != null ? getContentResolver().getType(uri) : "image/jpeg";
        final String ext = mime.contains("png") ? "png" : "jpg";
        client.run(() -> readBytes(uri), new SupabaseClient.Callback<byte[]>() {
            @Override public void onSuccess(byte[] bytes) {
                save(name, category, size, finalPrice, desc, bytes, mime, ext);
            }
            @Override public void onError(String message) {
                resetButton();
                Ui.toast(AddListingActivity.this, message);
            }
        });
    }

    private void save(String name, String category, String size, Double price, String desc,
                      byte[] bytes, String mime, String ext) {
        repo.createItem(name, category, size, allowSwap, allowBuy, allowBid, price, desc, bytes, mime, ext,
                new SupabaseClient.Callback<Void>() {
                    @Override public void onSuccess(Void r) {
                        Ui.toast(AddListingActivity.this, "Posted! Your item is now on Home.");
                        finish();
                    }
                    @Override public void onError(String message) {
                        resetButton();
                        Ui.toast(AddListingActivity.this, message);
                    }
                });
    }

    private byte[] readBytes(Uri uri) throws Exception {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new Exception("Could not open the photo");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > MAX_BYTES) throw new Exception("Photo is too big (max 5MB)");
            }
            return out.toByteArray();
        }
    }

    private void resetButton() {
        btnPost.setEnabled(true);
        btnPost.setText("Post Listing");
    }
}