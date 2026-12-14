package com.wardiyat.plus
import android.content.*
import android.widget.Toast
class AdhanReceiver: BroadcastReceiver(){ override fun onReceive(c:Context,i:Intent){ Toast.makeText(c,"وقت البريك - الأذان",Toast.LENGTH_LONG).show() } }
