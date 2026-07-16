package com.example.rccarcontroller;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;

public class MainActivity extends AppCompatActivity {
    private static final int REQUEST_ENABLE_BT = 1;
    private static final int REQUEST_PERMISSIONS = 2;
    private static final int REQUEST_DEVICE_LIST = 3;
    private static final UUID HC06_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private BluetoothAdapter bluetoothAdapter;
    private BluetoothDevice hc06Device;
    private BluetoothSocket bluetoothSocket;
    private OutputStream outputStream;
    private TextView statusText;
    private boolean isConnected = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI elements
        statusText = findViewById(R.id.statusText);
        Button bluetoothButton = findViewById(R.id.bluetoothButton);
        ImageButton upButton = findViewById(R.id.upButton); // Changed to ImageButton
        ImageButton downButton = findViewById(R.id.downButton); // Changed to ImageButton
        ImageButton leftButton = findViewById(R.id.leftButton); // Changed to ImageButton
        ImageButton rightButton = findViewById(R.id.rightButton); // Changed to ImageButton
        Button lowButton = findViewById(R.id.lowButton);
        Button mediumButton = findViewById(R.id.mediumButton);
        Button highButton = findViewById(R.id.highButton);
        Button fullButton = findViewById(R.id.fullButton);

        // Initialize Bluetooth adapter
        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
        if (bluetoothAdapter == null) {
            statusText.setText("Bluetooth not supported");
            return;
        }

        // Check and request permissions
        checkPermissions();

        // Button listeners
        bluetoothButton.setOnClickListener(v -> showBluetoothDevices());
        upButton.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                return handleTouch(event, "F", "0");
            }
        });
        downButton.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                return handleTouch(event, "B", "0");
            }
        });
        leftButton.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                return handleTouch(event, "L", "0");
            }
        });
        rightButton.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                return handleTouch(event, "R", "0");
            }
        });
        lowButton.setOnClickListener(v -> sendCommand("1"));
        mediumButton.setOnClickListener(v -> sendCommand("2"));
        highButton.setOnClickListener(v -> sendCommand("3"));
        fullButton.setOnClickListener(v -> sendCommand("4"));
    }

    private void checkPermissions() {
        String[] permissions = {
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.ACCESS_FINE_LOCATION
        };
        ArrayList<String> permissionsNeeded = new ArrayList<>();
        for (String permission : permissions) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(permission);
            }
        }
        if (!permissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(this, permissionsNeeded.toArray(new String[0]), REQUEST_PERMISSIONS);
        }
    }

    private void showBluetoothDevices() {
        if (!bluetoothAdapter.isEnabled()) {
            Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
            startActivityForResult(enableBtIntent, REQUEST_ENABLE_BT);
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Select Bluetooth Device");

        // Populate device list
        Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
        final String[] deviceNames = new String[pairedDevices.size()];
        final BluetoothDevice[] devices = new BluetoothDevice[pairedDevices.size()];
        int i = 0;
        for (BluetoothDevice device : pairedDevices) {
            deviceNames[i] = device.getName() + " (" + device.getAddress() + ")";
            devices[i] = device;
            i++;
        }

        if (deviceNames.length == 0) {
            builder.setMessage("No paired devices found.");
            builder.setPositiveButton("OK", (dialog, which) -> dialog.dismiss());
        } else {
            builder.setItems(deviceNames, (dialog, which) -> {
                hc06Device = devices[which];
                connectBluetooth(hc06Device);
                dialog.dismiss();
            });
            builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());
        }
        builder.show();
    }

    private boolean handleTouch(MotionEvent event, String pressCommand, String releaseCommand) {
        if (!isConnected || outputStream == null) {
            runOnUiThread(() -> Toast.makeText(this, "Not connected to Bluetooth", Toast.LENGTH_SHORT).show());
            return false;
        }
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                sendCommand(pressCommand);
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                sendCommand(releaseCommand);
                return true;
        }
        return false;
    }

    private void connectBluetooth(BluetoothDevice device) {
        hc06Device = device;
        new Thread(() -> {
            try {
                if (bluetoothSocket != null && bluetoothSocket.isConnected()) bluetoothSocket.close();
                bluetoothSocket = hc06Device.createRfcommSocketToServiceRecord(HC06_UUID);
                bluetoothSocket.connect();
                outputStream = bluetoothSocket.getOutputStream();
                runOnUiThread(() -> {
                    statusText.setText("Connected to " + hc06Device.getName());
                    isConnected = true;
                });
            } catch (IOException e) {
                runOnUiThread(() -> {
                    statusText.setText("Connection failed: " + e.getMessage());
                    isConnected = false;
                });
            }
        }).start();
    }

    private void disconnectBluetooth() {
        if (isConnected) {
            try {
                sendCommand("0"); // Stop car before disconnect
                if (outputStream != null) outputStream.close();
                if (bluetoothSocket != null) bluetoothSocket.close();
                runOnUiThread(() -> {
                    statusText.setText("Disconnected");
                    isConnected = false;
                });
            } catch (IOException e) {
                runOnUiThread(() -> statusText.setText("Disconnect failed: " + e.getMessage()));
            }
        }
    }

    private void sendCommand(String command) {
        if (!isConnected || outputStream == null) {
            runOnUiThread(() -> Toast.makeText(this, "Not connected to Bluetooth", Toast.LENGTH_SHORT).show());
            return;
        }
        new Thread(() -> {
            try {
                outputStream.write(command.getBytes());
                runOnUiThread(() -> Toast.makeText(this, "Sent: " + command, Toast.LENGTH_SHORT).show());
            } catch (IOException e) {
                runOnUiThread(() -> Toast.makeText(this, "Send failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_ENABLE_BT && resultCode == RESULT_OK) {
            showBluetoothDevices();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_PERMISSIONS) {
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Permissions required for Bluetooth", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        disconnectBluetooth();
    }
}