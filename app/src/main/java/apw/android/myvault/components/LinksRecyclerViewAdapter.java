package apw.android.myvault.components;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

import apw.android.myvault.R;
import apw.android.myvault.enums.LinkEntry;

public class LinksRecyclerViewAdapter extends RecyclerView.Adapter<LinksRecyclerViewAdapter.LinksViewHolder> {

    private List<LinkEntry> linksList = new ArrayList<>();
    private final Context context;
    private final LinkClickListener listener;

    public interface LinkClickListener {
        void onClick(LinkEntry links);
        void onLongClick(LinkEntry links, View view);
    }

    static class LinksViewHolder extends RecyclerView.ViewHolder {
        TextView urlText;
        ImageView icon;

        public LinksViewHolder(@NonNull @NotNull View itemView) {
            super(itemView);
            urlText = itemView.findViewById(R.id.link_url);
            icon = itemView.findViewById(R.id.url);
        }
    }

    public LinksRecyclerViewAdapter(Context context, LinkClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void setLinksList(List<LinkEntry> linksList) {
        this.linksList = linksList;
        notifyDataSetChanged();
    }

    @Override
    public LinksViewHolder onCreateViewHolder(ViewGroup viewGroup, int i) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_link, viewGroup, false);
        return new LinksViewHolder(view);
    }

    @Override
    public void onBindViewHolder(LinksViewHolder viewHolder, int i) {
        LinkEntry link = linksList.get(i);
        viewHolder.urlText.setText(link.getURL());

        // Icon click → copy link
        viewHolder.icon.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                ClipData clip = ClipData.newPlainText("Copied Link", link.getURL());
                clipboard.setPrimaryClip(clip);
                Toast.makeText(context, "Link copied!", Toast.LENGTH_SHORT).show();
            }
        });
        viewHolder.itemView.setOnClickListener(v -> listener.onClick(link));
        viewHolder.itemView.setOnLongClickListener(v -> {
            listener.onLongClick(link, v);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return linksList.size();
    }
}