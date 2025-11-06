package com.example.aquapet

import android.animation.*
import android.content.Intent
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.AccelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    // --- UI VIEWS ---
    private lateinit var gameArea: FrameLayout
    private lateinit var pbExp: ProgressBar
    private lateinit var tvStage: TextView
    private lateinit var tvExpNum: TextView
    private lateinit var btnMusic: ImageButton
    private lateinit var btnPausePlay: ImageButton
    private lateinit var fish: ImageView

    // --- SOUND & MUSIC ---
    private var mediaPlayer: MediaPlayer? = null
    private lateinit var clickSound: MediaPlayer
    private lateinit var holdSound: MediaPlayer // You can use this for special items
    private var isMuted = false

    // --- GAME STATE ---
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isPaused = false
    private var isGameOver = false
    private var stage = 1
    private var currentExp = 0
    private var expGoal = 25

    // --- ANIMATION & SPAWNING ---
    private var fishAnimator: AnimatorSet? = null
    private var trashIntervalMs = 3500L
    private var oilIntervalMs = 8000L

    private val trashSpawner = object : Runnable {
        override fun run() {
            if (!isGameOver && !isPaused) {
                spawnTrash()
                mainHandler.postDelayed(this, trashIntervalMs)
            }
        }
    }

    private val oilSpawner = object : Runnable {
        override fun run() {
            if (!isGameOver && !isPaused) {
                spawnOil()
                mainHandler.postDelayed(this, oilIntervalMs)
            }
        }
    }


    // --- ACTIVITY LIFECYCLE ---
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize all views
        gameArea = findViewById(R.id.gameArea)
        pbExp = findViewById(R.id.pbExp)
        tvStage = findViewById(R.id.tvStage)
        tvExpNum = findViewById(R.id.tvExpNum)
        btnMusic = findViewById(R.id.btnMusic)
        btnPausePlay = findViewById(R.id.btnPausePlay)

        // Setup sounds and controls
        setupMusic()
        clickSound = MediaPlayer.create(this, R.raw.pop_sound)
        holdSound = MediaPlayer.create(this, R.raw.hold_sound)
        btnMusic.setOnClickListener { toggleMusic() }
        btnPausePlay.setOnClickListener { togglePauseResume() }

        // Wait for the layout to be ready before starting the game
        gameArea.viewTreeObserver.addOnGlobalLayoutListener(object :
            android.view.ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                // This ensures gameArea has a width and height before we use it
                gameArea.viewTreeObserver.removeOnGlobalLayoutListener(this)
                initStage(stage)
                spawnFish()
                startGame()
            }
        })
    }

    override fun onPause() {
        super.onPause()
        pauseGame() // A good practice to pause the game if the user leaves the app
    }

    override fun onResume() {
        super.onResume()
        // We don't automatically resume here; user must press play button
        // This prevents the game from auto-starting when they return to the app
    }

    override fun onDestroy() {
        super.onDestroy()
        // Clean up all resources to prevent memory leaks
        mainHandler.removeCallbacksAndMessages(null)
        mediaPlayer?.release()
        clickSound.release()
        holdSound.release()
        mediaPlayer = null
    }

    override fun onBackPressed() {
        if (!isPaused) {
            pauseGame() // Pause the game before showing the dialog
        }

        AlertDialog.Builder(this)
            .setTitle("Exit Game?")
            .setMessage("Are you sure you want to return to the home screen?")
            .setPositiveButton("Yes") { _, _ ->
                val intent = Intent(this, HomeActivity::class.java)
                startActivity(intent)
                finish() // Close the MainActivity
            }
            .setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
                // Optionally, you can resume the game here if you want
                // resumeGame()
            }
            .setCancelable(false) // Prevent dismissing by tapping outside
            .show()
    }


    // --- GAME CONTROL ---
    private fun startGame() {
        isGameOver = false
        mainHandler.post(trashSpawner)
        mainHandler.post(oilSpawner)
        moveFishUpward() // Start the fish animation
    }

    private fun pauseGame() {
        if (isPaused || isGameOver) return // Don't do anything if already paused or game over
        isPaused = true
        btnPausePlay.setImageResource(R.drawable.ic_play)
        mediaPlayer?.pause()
        fishAnimator?.pause()
        mainHandler.removeCallbacks(trashSpawner)
        mainHandler.removeCallbacks(oilSpawner)
        Toast.makeText(this, "Game Paused", Toast.LENGTH_SHORT).show()
    }

    private fun resumeGame() {
        if (!isPaused || isGameOver) return // Don't do anything if not paused
        isPaused = false
        btnPausePlay.setImageResource(R.drawable.ic_pause)
        if (!isMuted) mediaPlayer?.start()
        fishAnimator?.resume()
        // Restart the spawners
        mainHandler.post(trashSpawner)
        mainHandler.post(oilSpawner)
        Toast.makeText(this, "Game Resumed", Toast.LENGTH_SHORT).show()
    }

    private fun togglePauseResume() {
        if (isPaused) {
            resumeGame()
        } else {
            pauseGame()
        }
    }


    // --- MUSIC & SOUND ---
    private fun setupMusic() {
        mediaPlayer = MediaPlayer.create(this, R.raw.ocean_music)
        mediaPlayer?.isLooping = true
        if (!isMuted) mediaPlayer?.start()
    }

    private fun toggleMusic() {
        isMuted = !isMuted
        if (isMuted) {
            mediaPlayer?.pause()
            btnMusic.setImageResource(R.drawable.ic_volume_off)
        } else {
            if (!isPaused) mediaPlayer?.start() // Only start music if game isn't paused
            btnMusic.setImageResource(R.drawable.ic_volume_on)
        }
    }

    private fun playClickSound() {
        if (!isMuted) {
            clickSound.seekTo(0)
            clickSound.start()
        }
    }


    // --- STAGE & EXP ---
    private fun initStage(stageNum: Int) {
        stage = stageNum
        currentExp = 0
        expGoal = 25 * stage // Make each stage progressively harder
        tvStage.text = "Stage: $stage"
        pbExp.max = expGoal
        updateExpUI()
    }

    private fun addExp(amount: Int) {
        if (isGameOver) return
        currentExp += amount
        if (currentExp >= expGoal) {
            // LEVEL UP!
            initStage(stage + 1)
            Toast.makeText(this, "Level Up!", Toast.LENGTH_SHORT).show()
        }
        updateExpUI()
    }

    private fun updateExpUI() {
        pbExp.progress = currentExp
        tvExpNum.text = "$currentExp / $expGoal"
    }


    // --- SPAWNING & OBJECTS ---
    private fun spawnFish() {
        fish = ImageView(this).apply {
            setImageResource(R.drawable.dory) // Ensure 'fish_image.png' is in res/drawable
            layoutParams = FrameLayout.LayoutParams(150, 150)
        }
        gameArea.addView(fish)
        fish.x = (gameArea.width - fish.width) / 2f
        fish.y = (gameArea.height - fish.height) / 2f
    }

    private fun moveFishUpward() {
        // This creates a gentle, continuous floating animation
        val screenHeight = resources.displayMetrics.heightPixels.toFloat()
        val randomY = Random.nextFloat() * screenHeight * 0.7f // Move within top 70%

        val moveUp = ObjectAnimator.ofFloat(fish, "translationY", -randomY).apply {
            duration = Random.nextLong(2500, 4500)
            interpolator = AccelerateDecelerateInterpolator()
        }
        val moveDown = ObjectAnimator.ofFloat(fish, "translationY", 0f).apply {
            duration = Random.nextLong(2500, 4500)
            interpolator = AccelerateDecelerateInterpolator()
        }

        fishAnimator = AnimatorSet().apply {
            playSequentially(moveUp, moveDown)
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (!isGameOver) {
                        animation.start() // Loop the animation
                    }
                }
            })
            start()
        }
    }

    private fun spawnTrash() {
        val trash = ImageView(this).apply {
            setImageResource(R.drawable.ic_trash) // Ensure 'ic_trash.png' is in res/drawable
            layoutParams = FrameLayout.LayoutParams(100, 100)
            x = Random.nextInt(0, gameArea.width - this.width).toFloat()
            y = -120f // Start above the screen
        }
        gameArea.addView(trash)

        val animator = ObjectAnimator.ofFloat(trash, View.TRANSLATION_Y, gameArea.height.toFloat()).apply {
            duration = Random.nextLong(4000, 7000)
            interpolator = LinearInterpolator()
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    gameArea.removeView(trash)
                }
            })
        }
        animator.start()

        trash.setOnClickListener {
            playClickSound()
            addExp(5)
            gameArea.removeView(it)
            animator.cancel()
        }
    }

    private fun spawnOil() {
        val oil = ImageView(this).apply {
            setImageResource(R.drawable.ic_oil) // Ensure 'ic_oil.png' is in res/drawable
            layoutParams = FrameLayout.LayoutParams(160, 160)
            x = Random.nextInt(0, gameArea.width - this.width).toFloat()
            y = -200f
            alpha = 0.8f
        }
        gameArea.addView(oil)

        val animator = ObjectAnimator.ofFloat(oil, View.TRANSLATION_Y, gameArea.height.toFloat()).apply {
            duration = Random.nextLong(5000, 9000)
            interpolator = AccelerateInterpolator()
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    gameArea.removeView(oil)
                }
            })
        }
        animator.start()

        oil.setOnClickListener {
            playClickSound()
            addExp(10)
            gameArea.removeView(it)
            animator.cancel()
        }
    }
}
