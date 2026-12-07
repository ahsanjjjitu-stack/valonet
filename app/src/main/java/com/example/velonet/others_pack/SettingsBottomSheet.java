package com.example.velonet.others_pack;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;

import com.example.velonet.R;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class SettingsBottomSheet extends BottomSheetDialogFragment {

    public interface OnUnitChangedListener {
        void onSpeedUnitChanged(String newUnit);
    }

    private OnUnitChangedListener unitChangedListener;
    private AppPreferences prefs;

    private TextView segMbps;
    private TextView segMbs;

    public void setOnUnitChangedListener(OnUnitChangedListener listener) {
        this.unitChangedListener = listener;
    }

    @Override
    public int getTheme() {
        return R.style.VeloSheetTheme;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefs = new AppPreferences(requireContext());

        segMbps = view.findViewById(R.id.segMbps);
        segMbs = view.findViewById(R.id.segMbs);

        view.findViewById(R.id.btnCloseSheet).setOnClickListener(v -> dismiss());

        updateUnitSegmentUi(prefs.getSpeedUnit());

        segMbps.setOnClickListener(v -> selectUnit(AppPreferences.UNIT_MBPS));
        segMbs.setOnClickListener(v -> selectUnit(AppPreferences.UNIT_MB_S));

        SwitchCompat switchSave = view.findViewById(R.id.switchSave);
        switchSave.setChecked(prefs.isSaveResultsEnabled());
        switchSave.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.setSaveResultsEnabled(isChecked));
    }

    private void selectUnit(String unit) {
        String current = prefs.getSpeedUnit();
        if (current.equals(unit)) {
            return;
        }
        prefs.setSpeedUnit(unit);
        updateUnitSegmentUi(unit);

        if (unitChangedListener != null) {
            unitChangedListener.onSpeedUnitChanged(unit);
        }
    }

    private void updateUnitSegmentUi(String unit) {
        boolean isMbs = AppPreferences.UNIT_MB_S.equals(unit);

        if (isMbs) {
            segMbs.setBackgroundResource(R.drawable.bg_seg_selected);
            segMbs.setTextColor(ContextCompat.getColor(requireContext(), R.color.vn_on_mint));

            segMbps.setBackground(null);
            segMbps.setTextColor(ContextCompat.getColor(requireContext(), R.color.vn_muted));
        } else {
            segMbps.setBackgroundResource(R.drawable.bg_seg_selected);
            segMbps.setTextColor(ContextCompat.getColor(requireContext(), R.color.vn_on_mint));

            segMbs.setBackground(null);
            segMbs.setTextColor(ContextCompat.getColor(requireContext(), R.color.vn_muted));
        }
    }
}