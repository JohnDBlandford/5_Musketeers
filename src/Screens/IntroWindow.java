package Screens;

import Engine.*;
import SpriteFont.SpriteFont;
import Engine.Keyboard;
import Engine.Key;
import SpriteFont.MonoSpriteFont;

import java.awt.*;

public class IntroWindow extends Screen {
    protected KeyLocker keyLocker = new KeyLocker();
    protected PlayLevelScreen playLevelScreen;
    private final MonoSpriteFont hudFont = new MonoSpriteFont();
    public int page = 1;

    public IntroWindow(PlayLevelScreen playLevelScreen) {
        this.playLevelScreen = playLevelScreen;
        initialize();
    }


    public void initialize() {


    }

    public void update() {

        if(Keyboard.isKeyDown(Key.ENTER) && !keyLocker.isKeyLocked(Key.ENTER)) {
            keyLocker.lockKey(Key.ENTER);

            playLevelScreen.closeIntroWindow();
        }
        if(Keyboard.isKeyUp(Key.ENTER)){
            keyLocker.unlockKey(Key.ENTER);
        }

        if(Keyboard.isKeyDown(Key.LEFT) && !keyLocker.isKeyLocked(Key.LEFT) && page != 1) {
            keyLocker.lockKey(Key.LEFT);
            page = page - 1;
            System.out.println("left" + page);
        }
        if(Keyboard.isKeyUp(Key.LEFT)){
            keyLocker.unlockKey(Key.LEFT);
        }


        if(Keyboard.isKeyDown(Key.RIGHT) && !keyLocker.isKeyLocked(Key.RIGHT)) {
            keyLocker.lockKey(Key.RIGHT);

            page = page + 1;
            System.out.println("right" + page);

        }
        if(Keyboard.isKeyUp(Key.RIGHT)){
            keyLocker.unlockKey(Key.RIGHT);
        }


    }

    public void draw(GraphicsHandler graphicsHandler) {
        int w = ScreenManager.getScreenWidth();
        int h = ScreenManager.getScreenHeight();
        graphicsHandler.drawRectangle(10,10,w-21,h-21, new Color(214, 178, 110),5);
        graphicsHandler.drawRectangle(20, 20, w - 41, h - 41, new Color( 110, 18, 18), 3);
        hudFont.draw(graphicsHandler, "HOW TO PLAY", 310, 30, 2, 1, Color.WHITE);

        if (page == 1) {
            hudFont.draw(graphicsHandler, "BASIC CONTROLS", 30, 60, 2, 1, Color.GRAY);
            graphicsHandler.drawRectangle(30, 78, 720, 1, new Color(110, 18, 18), 2);

            hudFont.draw(graphicsHandler, "WASD / ARROWS", 30, 85, 2, 1, Color.YELLOW);
            hudFont.draw(graphicsHandler, "MOVE", 220, 85, 2, 1, Color.WHITE);

            hudFont.draw(graphicsHandler, "ENTER", 30, 110, 2, 1, Color.YELLOW);
            hudFont.draw(graphicsHandler, "TALK / INTERACT", 220, 110, 2, 1, Color.WHITE);

            hudFont.draw(graphicsHandler, "P", 30, 135, 2, 1, Color.YELLOW);
            hudFont.draw(graphicsHandler, "PAUSE / CONTROLS", 220, 135, 2, 1, Color.WHITE);

            hudFont.draw(graphicsHandler, "I", 30, 160, 2, 1, Color.YELLOW);
            hudFont.draw(graphicsHandler, "INVENTORY", 220, 160, 2, 1, Color.WHITE);

            hudFont.draw(graphicsHandler, "M", 30, 185, 2, 1, Color.YELLOW);
            hudFont.draw(graphicsHandler, "WORLD MAP", 220, 185, 2, 1, Color.WHITE);

            hudFont.draw(graphicsHandler, "Q", 30, 205, 2, 1, Color.YELLOW);
            hudFont.draw(graphicsHandler, "QUEST JOURNAL", 220, 205, 2, 1, Color.WHITE);

            hudFont.draw(graphicsHandler, "K / L", 30, 225, 2, 1, Color.YELLOW);
            hudFont.draw(graphicsHandler, "SAVE / LOAD", 220, 225, 2, 1, Color.WHITE);

            hudFont.draw(graphicsHandler, "NOTE: AT THE BOTTOM OF EACH SCREEN THERE IS A LIST OF CONTROLS.", 30, 245, 1, 1, Color.YELLOW);


            hudFont.draw(graphicsHandler, "SURVIVAL SYSTEM", 30, 280, 2, 1, Color.GRAY);
            graphicsHandler.drawRectangle(30, 298, 720, 1, new Color(110, 18, 18), 2);
            hudFont.draw(graphicsHandler, "YOUR FOOD AND WATER BARS ARE IN THE BOTTOM LEFT.", 30, 305, 2, 1, Color.WHITE);
            hudFont.draw(graphicsHandler, "THEY DRAIN AS YOU EXPLORE. LET THEM RUN OUT AND ", 30, 325, 2, 1, Color.WHITE);
            hudFont.draw(graphicsHandler, "YOU WILL START LOSING HP. PRESS I TO OPEN YOUR", 30, 345, 2, 1, Color.WHITE);
            hudFont.draw(graphicsHandler, "INVENTORY AND EAT OR DRINK.", 30, 365, 2, 1, Color.WHITE);

        }



        if(page == 2) {

            hudFont.draw(graphicsHandler, "CHESTS", 30, 60, 2, 1, Color.GRAY);
            graphicsHandler.drawRectangle(30, 78, 720, 1, new Color(110, 18, 18), 2);

            hudFont.draw(graphicsHandler, "CHESTS ARE HIDDEN AROUND EACH WORLD. WALK UP TO ONE", 30, 85, 2, 1, Color.WHITE);
            hudFont.draw(graphicsHandler, "AND PRESS ENTER TO OPEN IT, FOR GOLD, SUPPLIES,", 30, 105, 2, 1, Color.WHITE);
            hudFont.draw(graphicsHandler, "OR NEW GEAR. ", 30, 125, 2, 1, Color.WHITE);

            hudFont.draw(graphicsHandler, "BATTLES", 30, 165, 2, 1, Color.GRAY);
            graphicsHandler.drawRectangle(30, 183, 720, 1, new Color(110, 18, 18), 2);

            hudFont.draw(graphicsHandler, "BATTLES ARE TURN BASED. ON YOUR TURN, PICK AN ABILITY", 30, 190, 2, 1, Color.WHITE);
            hudFont.draw(graphicsHandler, "WITH THE ARROW KEYS AND PRESS ENTER TO USE IT. DEFEAT", 30, 215, 2, 1, Color.WHITE);
            hudFont.draw(graphicsHandler, "ENEMIES TO EARN XP AND GOLD.IF YOUR HP HITS 0, YOU LOSE. ", 30, 240, 2, 1, Color.WHITE);


            hudFont.draw(graphicsHandler, "BUILDINGS & SHOPS", 30, 280, 2, 1, Color.GRAY);
            graphicsHandler.drawRectangle(30, 297, 720, 1, new Color(110, 18, 18), 2);

            hudFont.draw(graphicsHandler, "SOME BUILDINGS CAN BE ENTERED. WALK THROUGH THE DOOR", 30, 305, 2, 1, Color.WHITE);
            hudFont.draw(graphicsHandler, "TO GO INSIDE. LOOK FOR THE MERCHANT TO SPEND YOUR GOLD ", 30, 330, 2, 1, Color.WHITE);
            hudFont.draw(graphicsHandler, "ON FOOD, WATER, AND GEAR. ", 30, 355, 2, 1, Color.WHITE);

        }


        hudFont.draw(graphicsHandler, "PAGE " + page, 350, 520, 2, 1, Color.WHITE);
        hudFont.draw(graphicsHandler, "RIGHT ARROW = PREV PAGE", 28, 530, 1, 1, Color.GRAY);
        hudFont.draw(graphicsHandler, "LEFT ARROW = NEXT PAGE", 600, 530, 1, 1, Color.GRAY);


        // BY COMPLETEING QUESTS YOU UNLOCK MORE WORLDS
        //PRESS ENTER TO CONTINUE

    }

}