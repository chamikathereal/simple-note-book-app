package lk.javainstitute.app18;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import lk.javainstitute.app18.model.SQLiteHelper;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Button button1 = findViewById(R.id.button1);
        button1.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                Intent i = new Intent(MainActivity.this, CreateNoteActivity.class);
                startActivity(i);

            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();

        RecyclerView recyclerView1 = findViewById(R.id.recyclerView1);

        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(
                new ItemTouchHelper.Callback() {
                    @Override
                    public int getMovementFlags(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
                        return makeMovementFlags(0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT);
                    }

                    @Override
                    public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                        return false;
                    }

                    @Override
                    public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                        Log.i("MyNoteBookLog", "onSwiped");

                        NoteListAdapter.NoteViewHolder holder = (NoteListAdapter.NoteViewHolder) viewHolder;
                        NoteListAdapter adapter = (NoteListAdapter) recyclerView1.getAdapter();
                        adapter.removeItem(viewHolder.getAdapterPosition());

                        SQLiteHelper sqLiteHelper = new SQLiteHelper(
                                viewHolder.itemView.getContext(),
                                "mynotebook.db",
                                null,
                                1
                        );

                        new Thread(new Runnable() {
                            @Override
                            public void run() {
                                SQLiteDatabase sqLiteDatabase = sqLiteHelper.getWritableDatabase();
                                int row = sqLiteDatabase.delete(
                                        "notes",
                                        "`id`=?",
                                        new String[]{holder.id}
                                );

                                Log.i("MyNoteBookLog", row + " Row Deleted");

                                Cursor updatedCursor = sqLiteDatabase.query(
                                        "notes",
                                        null,
                                        null,
                                        null,
                                        null,
                                        null,
                                        "`id` DESC"
                                );

                                // Update the adapter on the main thread
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        NoteListAdapter adapter = (NoteListAdapter) recyclerView1.getAdapter();
                                        adapter.updateCursor(updatedCursor);
                                    }
                                });

                            }
                        }).start();


                    }
                });
        itemTouchHelper.attachToRecyclerView(recyclerView1);


        LinearLayoutManager layoutManager = new LinearLayoutManager(MainActivity.this);
        layoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        recyclerView1.setLayoutManager(layoutManager);

        SQLiteHelper sqLiteHelper = new SQLiteHelper(
                MainActivity.this,
                "mynotebook.db",
                null,
                1
        );

        new Thread(new Runnable() {
            @Override
            public void run() {
                SQLiteDatabase sqLiteDatabase = sqLiteHelper.getReadableDatabase();

                Cursor cursor = sqLiteDatabase.query(
                        "notes",
                        null,
                        null,
                        null,
                        null,
                        null,
                        "`id` DESC"
                );

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        NoteListAdapter noteListAdapter = new NoteListAdapter(cursor);
                        recyclerView1.setAdapter(noteListAdapter);
                    }
                });
            }
        }).start();
    }
}

class NoteListAdapter extends RecyclerView.Adapter<NoteListAdapter.NoteViewHolder> {

    Cursor cursor;

    public NoteListAdapter(Cursor cursor) {
        this.cursor = cursor;
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {

        TextView titleView;
        TextView contentView;
        TextView date_createdView;
        View containerView;

        String id;


        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            titleView = itemView.findViewById(R.id.textView5);
            contentView = itemView.findViewById(R.id.textView6);
            date_createdView = itemView.findViewById(R.id.textView7);
            containerView = itemView;
        }
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        View view = inflater.inflate(R.layout.note_item, parent, false);
        NoteViewHolder noteViewHolder = new NoteViewHolder(view);

        return noteViewHolder;
    }

    @Override
    public void onBindViewHolder(@NonNull NoteListAdapter.NoteViewHolder holder, int position) {

        cursor.moveToPosition(position);

        holder.id = cursor.getString(0);
        String title = cursor.getString(1);
        String content = cursor.getString(2);
        String dateCreated = cursor.getString(3);


        holder.titleView.setText(title);
        holder.contentView.setText(content);
        holder.date_createdView.setText(dateCreated);

        holder.containerView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(view.getContext(), CreateNoteActivity.class);
                intent.putExtra("id", holder.id);
                intent.putExtra("title", title);
                intent.putExtra("content", content);
                view.getContext().startActivity(intent);
            }
        });

    }

    @Override
    public int getItemCount() {
        return cursor.getCount();
    }

    public void removeItem(int position) {
        notifyItemRemoved(position);
    }

    public void updateCursor(Cursor newCursor) {
        if (cursor != null) {
            cursor.close(); // Close the old Cursor to avoid memory leaks
        }
        cursor = newCursor;
        notifyDataSetChanged(); // Notify the adapter to refresh the data
    }
}
