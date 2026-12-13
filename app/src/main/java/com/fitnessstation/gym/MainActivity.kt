package com.fitnessstation.gym

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.gravity = Gravity.CENTER
        layout.setPadding(30, 30, 30, 30)
        layout.setBackgroundColor(Color.rgb(15, 15, 15))

        val title = TextView(this)
        title.text = "FITNESS STATION GYM"
        title.textSize = 28f
        title.setTextColor(Color.RED)
        title.gravity = Gravity.CENTER

        val tagline = TextView(this)
        tagline.text = "UNLEASH YOUR BEAST."
        tagline.textSize = 16f
        tagline.setTextColor(Color.WHITE)
        tagline.gravity = Gravity.CENTER

        val owner = Button(this)
        owner.text = "OWNER LOGIN"

        val member = Button(this)
        member.text = "MEMBER LOGIN"

        owner.setOnClickListener {
            Toast.makeText(this, "Owner Login Coming Soon", Toast.LENGTH_SHORT).show()
        }

        member.setOnClickListener {
            Toast.makeText(this, "Member Login Coming Soon", Toast.LENGTH_SHORT).show()
        }

        layout.addView(title)
        layout.addView(tagline)
        layout.addView(owner)
        layout.addView(member)

        setContentView(layout)
    }
}
