package com.example.rccarcontroller;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.Set;

public class BluetoothDeviceListActivity extends AppCompatActivity {
    private BluetoothAdapter bluetoothAdapter;
    private ArrayList<BluetoothDevice> devices = new ArrayList<>();
    private ArrayList<String> deviceNames = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bluetooth_device_list);

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        ListView listView = findViewById(R.id.pairedDevicesList);
        Button connectButton = findViewById(R.id.connectSelectedButton);

        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
        for (BluetoothDevice device : pairedDevices) {
            devices.add(device);
            deviceNames.add(device.getName() + "\n" + device.getAddress());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, deviceNames);
        listView.setAdapter(adapter);

        listView.setOnItemClickListener((parent, view, position, id) -> {
            Intent result = new Intent();
            result.putExtra("device_address", devices.get(position).getAddress());
            setResult(RESULT_OK, result);
            finish();
        });

        connectButton.setOnClickListener(v -> {
            int selectedPosition = listView.getCheckedItemPosition();
            if (selectedPosition >= 0) {
                Intent result = new Intent();
                result.putExtra("device_address", devices.get(selectedPosition).getAddress());
                setResult(RESULT_OK, result);
                finish();
            }
        });
    }
}