package com.voorbeeld.atakplugin.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.atak.plugins.impl.PluginLayoutInflater;
import com.atakmap.android.dropdown.DropDown;
import com.atakmap.android.dropdown.DropDownReceiver;
import com.atakmap.android.maps.MapView;
import com.voorbeeld.atakplugin.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FormReviewDropDownReceiver extends DropDownReceiver implements DropDown.OnStateListener {

    public static final String SHOW_FORM_REVIEW = "com.voorbeeld.atakplugin.SHOW_FORM_REVIEW";

    private final Context pluginContext;
    private View rootView;

    private TextView tvStatusBadge;
    private TextView tvFormSummary;
    private RadioGroup rgDecision;
    private RadioButton rbAccept;
    private RadioButton rbReject;
    private LinearLayout panelAccept;
    private LinearLayout panelReject;
    private EditText etSignerName;
    private SignatureView signatureView;
    private Spinner spRejectReason;
    private EditText etRejectComment;
    private Button btnConfirm;

    private String currentFormId = "FM-2026-084";

    public FormReviewDropDownReceiver(MapView mapView, Context pluginContext) {
        super(mapView);
        this.pluginContext = pluginContext;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!SHOW_FORM_REVIEW.equals(intent.getAction())) {
            return;
        }

        if (intent.hasExtra("form_id")) {
            currentFormId = intent.getStringExtra("form_id");
        }

        if (rootView == null) {
            initView();
        }

        String summary = intent.hasExtra("summary")
                ? intent.getStringExtra("summary")
                : "Type: Voertuig & Materieel Inspectie\nLocatie: 51.5942° N, 4.9218° E\nStatus: In afwachting";

        bindFormData(currentFormId, summary);

        showDropDown(
                rootView,
                HALF_WIDTH, FULL_HEIGHT,
                FULL_WIDTH, HALF_HEIGHT,
                false, this
        );
    }

    private void initView() {
        rootView = PluginLayoutInflater.inflate(pluginContext, R.layout.form_review_dropdown, null);

        tvStatusBadge = rootView.findViewById(R.id.tvStatusBadge);
        tvFormSummary = rootView.findViewById(R.id.tvFormSummary);
        rgDecision = rootView.findViewById(R.id.rgDecision);
        rbAccept = rootView.findViewById(R.id.rbAccept);
        rbReject = rootView.findViewById(R.id.rbReject);
        panelAccept = rootView.findViewById(R.id.panelAccept);
        panelReject = rootView.findViewById(R.id.panelReject);
        etSignerName = rootView.findViewById(R.id.etSignerName);
        signatureView = rootView.findViewById(R.id.signatureView);
        signatureView.setStrokeColor(ContextCompat.getColor(pluginContext, R.color.atak_signature_stroke));
        spRejectReason = rootView.findViewById(R.id.spRejectReason);
        etRejectComment = rootView.findViewById(R.id.etRejectComment);
        btnConfirm = rootView.findViewById(R.id.btnConfirm);

        ImageButton btnClose = rootView.findViewById(R.id.btnClose);
        Button btnClearSignature = rootView.findViewById(R.id.btnClearSignature);
        Button btnCancel = rootView.findViewById(R.id.btnCancel);

        String[] reasons = new String[]{
                "Kies een reden...",
                "Onvolledige gegevens",
                "Onjuiste locatie of serienummer",
                "Materieel niet compleet",
                "Overig"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                pluginContext,
                R.layout.item_spinner_dark,
                reasons
        );
        adapter.setDropDownViewResource(R.layout.item_spinner_dark);
        spRejectReason.setAdapter(adapter);

        rgDecision.setOnCheckedChangeListener((group, checkedId) -> {
            boolean isAccept = checkedId == R.id.rbAccept;
            boolean isReject = checkedId == R.id.rbReject;

            panelAccept.setVisibility(isAccept ? View.VISIBLE : View.GONE);
            panelReject.setVisibility(isReject ? View.VISIBLE : View.GONE);
            tvStatusBadge.setText(isAccept ? "[ ACCEPTEREN ]" : isReject ? "[ AFWIJZEN ]" : "[ IN REVIEW ]");
            validateForm();
        });

        TextWatcher watcher = new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                validateForm();
            }
        };
        etSignerName.addTextChangedListener(watcher);
        etRejectComment.addTextChangedListener(watcher);

        spRejectReason.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                validateForm();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                validateForm();
            }
        });

        signatureView.setOnSignatureChangedListener(hasSig -> validateForm());

        btnClearSignature.setOnClickListener(v -> signatureView.clear());
        btnClose.setOnClickListener(v -> closeDropDown());
        btnCancel.setOnClickListener(v -> closeDropDown());

        btnConfirm.setOnClickListener(v -> submitDecision());
    }

    private void bindFormData(String formId, String summary) {
        tvFormSummary.setText("ID: " + formId + "\n" + summary);
        rgDecision.clearCheck();
        panelAccept.setVisibility(View.GONE);
        panelReject.setVisibility(View.GONE);
        etSignerName.setText("");
        etRejectComment.setText("");
        spRejectReason.setSelection(0);
        signatureView.clear();
        tvStatusBadge.setText("[ IN REVIEW ]");
        btnConfirm.setEnabled(false);
    }

    private void validateForm() {
        int checkedId = rgDecision.getCheckedRadioButtonId();
        if (checkedId == R.id.rbAccept) {
            String signer = etSignerName.getText().toString().trim();
            btnConfirm.setEnabled(!signer.isEmpty() && !signatureView.isEmpty());
            btnConfirm.setText("Ondertekenen & bevestigen");
        } else if (checkedId == R.id.rbReject) {
            int pos = spRejectReason.getSelectedItemPosition();
            String selectedReason = (String) spRejectReason.getSelectedItem();
            String comment = etRejectComment.getText().toString().trim();
            boolean reasonValid = pos > 0;
            boolean commentValid = !"Overig".equals(selectedReason) || !comment.isEmpty();
            btnConfirm.setEnabled(reasonValid && commentValid);
            btnConfirm.setText("Afwijzing bevestigen");
        } else {
            btnConfirm.setEnabled(false);
            btnConfirm.setText("Bevestigen");
        }
    }

    private void submitDecision() {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(new Date());

        if (rbAccept.isChecked()) {
            String signer = etSignerName.getText().toString().trim();
            File sigFile = saveSignaturePng(currentFormId);
            if (sigFile == null) {
                Toast.makeText(getMapView().getContext(), "Handtekening opslaan mislukt", Toast.LENGTH_SHORT).show();
                return;
            }
            tvStatusBadge.setText("[ GEACCEPTEERD ]");
            Toast.makeText(getMapView().getContext(), "Geaccepteerd door " + signer + " (" + timestamp + ")", Toast.LENGTH_SHORT).show();
            closeDropDown();
        } else if (rbReject.isChecked()) {
            String reason = (String) spRejectReason.getSelectedItem();
            String comment = etRejectComment.getText().toString().trim();
            tvStatusBadge.setText("[ AFGEWEZEN ]");
            Toast.makeText(getMapView().getContext(), "Afgewezen: " + reason + " (" + comment + ")", Toast.LENGTH_SHORT).show();
            closeDropDown();
        }
    }

    private File saveSignaturePng(String formId) {
        File dir = new File(pluginContext.getFilesDir(), "signatures");
        if (!dir.exists() && !dir.mkdirs()) {
            return null;
        }
        File outFile = new File(dir, formId + "_" + System.currentTimeMillis() + ".png");
        Bitmap bitmap = signatureView.toBitmap();
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.flush();
            return outFile;
        } catch (IOException e) {
            return null;
        } finally {
            bitmap.recycle();
        }
    }

    @Override
    public void onDropDownSelectionRemoved() {
    }

    @Override
    public void onDropDownClose() {
    }

    @Override
    public void onDropDownSizeChanged(double width, double height) {
    }

    @Override
    public void onDropDownVisible(boolean v) {
    }

    @Override
    protected void disposeImpl() {
        rootView = null;
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void afterTextChanged(Editable s) {
        }
    }
}
