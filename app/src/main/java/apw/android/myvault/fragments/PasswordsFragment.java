package apw.android.myvault.fragments;

import android.annotation.SuppressLint;
import android.content.*;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import apw.android.myvault.R;
import apw.android.myvault.components.PasswordsRecyclerViewAdapter;
import apw.android.myvault.database.PasswordsDAO;
import apw.android.myvault.databinding.PasswordsFragmentBinding;
import apw.android.myvault.enums.PasswordEntry;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class PasswordsFragment extends Fragment {

    private static final int WINDOW_FLAG = WindowManager.LayoutParams.FLAG_SECURE;
    private PasswordsFragmentBinding binding;
    private PasswordsRecyclerViewAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = PasswordsFragmentBinding.inflate(inflater, container, false);
        getActivity().getWindow().setFlags(WINDOW_FLAG, WINDOW_FLAG);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adapter = new PasswordsRecyclerViewAdapter(requireContext(), new PasswordsRecyclerViewAdapter.PasswordClickListener() {
            @Override
            public void onClick(PasswordEntry password) {
                showBottomSheet(requireContext(), password);
            }

            @Override
            public void onLongClick(PasswordEntry password, View view) {
                showPopupMenu(view, password);
            }
        });

        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onChanged() {
                super.onChanged();
                toggleEmptyView();
            }
        });

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerView.setAdapter(adapter);

        PasswordsDAO dao = new PasswordsDAO(requireContext());
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
        String sortOrder = prefs.getString("password_order", "newer");
        List<PasswordEntry> passwords = dao.getPasswords(sortOrder);
        adapter.setPasswordsList(passwords);
    }

    private void showPopupMenu(View view, PasswordEntry passwordEntry) {
        Context context = requireContext();
        PopupMenu popup = new PopupMenu(context, view);
        MenuInflater inflater = popup.getMenuInflater();
        inflater.inflate(R.menu.password_popup, popup.getMenu());

        popup.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.menu_delete) {
                PasswordsDAO dao = new PasswordsDAO(view.getContext());
                dao.removeEncryptedPassword(passwordEntry.getID());
                refresh();
                return true;
            }
            return false;
        });

        popup.show();
    }

    @SuppressLint("SetTextI18n")
    public void showBottomSheet(Context context, PasswordEntry passwordEntry) {
        View view = LayoutInflater.from(context).inflate(R.layout.password_info, null);
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(context);
        bottomSheetDialog.setContentView(view);

        TextView dialogTitle = view.findViewById(R.id.dialog_title);
        EditText username = view.findViewById(R.id.readonlyUsername);
        EditText password = view.findViewById(R.id.readpassword);

        ImageButton togglePasswordVisibilityBtn = view.findViewById(R.id.togglePasswordVisibilityBtn);

        togglePasswordVisibilityBtn.setOnClickListener(v -> {
            if (password.getInputType() ==
                    (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD)) {

                password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                togglePasswordVisibilityBtn.setImageResource(R.drawable.ic_visibility_off);
            } else {
                password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                togglePasswordVisibilityBtn.setImageResource(R.drawable.ic_visibility);
            }
            password.setSelection(password.getText().length()); // Keep cursor at end
        });
        ImageButton copyUsernameBtn = view.findViewById(R.id.copyUsernameBtn);
        ImageButton copyPasswordBtn = view.findViewById(R.id.copyPasswordBtn);

        MaterialButton actionButton = view.findViewById(R.id.Editbtn); 
        MaterialButton deleteButton = view.findViewById(R.id.deleteBtn);
        MaterialButton openUrl = view.findViewById(R.id.openLinkBtn);
        openUrl.setVisibility(View.GONE);

        dialogTitle.setText("Password Details");

        username.setText(passwordEntry.getUSERNAME());
        password.setText(passwordEntry.getPASSWORD());

        copyUsernameBtn.setOnClickListener(v -> copyToClipboard("Username", username.getText().toString()));
        copyPasswordBtn.setOnClickListener(v -> copyToClipboard("Password", password.getText().toString()));

        // Initially set to Edit mode
        actionButton.setText("Edit");
        actionButton.setOnClickListener(v -> {
            if (actionButton.getText().toString().equals("Edit")) {
                username.setInputType(InputType.TYPE_CLASS_TEXT);
                password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
                username.setEnabled(true);
                password.setEnabled(true);

                actionButton.setText("Save");
                deleteButton.setVisibility(View.GONE);
            } else {
                // Save changes
                PasswordsDAO dao = new PasswordsDAO(context);
                passwordEntry.setUSERNAME(username.getText().toString());
                passwordEntry.setPASSWORD(password.getText().toString());
                dao.updateEncryptedPassword(passwordEntry);

                Toast.makeText(context, "Updated successfully", Toast.LENGTH_SHORT).show();
                refresh();
                bottomSheetDialog.dismiss();
            }
        });

        deleteButton.setOnClickListener(v -> {
            PasswordsDAO dao = new PasswordsDAO(context);
            dao.removeEncryptedPassword(passwordEntry.getID());
            refresh();
            bottomSheetDialog.dismiss();
        });

        bottomSheetDialog.show();
    }

    private void copyToClipboard(String label, String text) {
        try {
            ClipboardManager clipBoard = (ClipboardManager) requireActivity().getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clipData = ClipData.newPlainText(label, text);
            if (clipBoard != null) {
                clipBoard.setPrimaryClip(clipData);
            }
            Toast.makeText(requireContext(), label + " copied to clipboard", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(requireContext(), "An error occurred", Toast.LENGTH_SHORT).show();
        }
    }

    public void refresh() {
        PasswordsDAO dao = new PasswordsDAO(requireContext());
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
        String sortOrder = prefs.getString("password_order", "newer");
        List<PasswordEntry> updatedLinks = dao.getPasswords(sortOrder);
        adapter.setPasswordsList(updatedLinks);
    }

    private void toggleEmptyView() {
        if (adapter.getItemCount() <= 0) {
            binding.recyclerView.setVisibility(View.GONE);
            binding.notFound.setVisibility(View.VISIBLE);
        } else {
            binding.recyclerView.setVisibility(View.VISIBLE);
            binding.notFound.setVisibility(View.GONE);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}