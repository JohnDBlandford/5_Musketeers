package GameObject;

import java.awt.image.BufferedImage;

public class SpriteSheet {
	protected BufferedImage image;
	protected int spriteWidth;
	protected int spriteHeight;
	protected int rowLength;
	protected int columnLength;
	protected int baseRow;
	protected int baseCol;
	protected boolean hasSpacing;

	public SpriteSheet(BufferedImage image, int spriteWidth, int spriteHeight) {
		this(image, spriteWidth, spriteHeight, 0, 0, true);
	}

	public SpriteSheet(BufferedImage image, int spriteWidth, int spriteHeight, int baseRow, int baseCol) {
		this(image, spriteWidth, spriteHeight, baseRow, baseCol, true);
	}

	public SpriteSheet(BufferedImage image, int spriteWidth, int spriteHeight, int baseRow, int baseCol, boolean hasSpacing) {
		this.image = image;
		this.spriteWidth = spriteWidth;
		this.spriteHeight = spriteHeight;
		this.rowLength = image.getHeight() / spriteHeight;
		this.columnLength = image.getWidth() / spriteWidth;
		this.baseRow = baseRow;
		this.baseCol = baseCol;
		this.hasSpacing = hasSpacing;
	}

	public BufferedImage getSprite(int spriteNumber, int animationNumber) {
		int actualRow = baseRow + spriteNumber;
		int actualCol = baseCol + animationNumber;
		int x = (actualCol * spriteWidth) + (hasSpacing ? actualCol : 0);
		int y = (actualRow * spriteHeight) + (hasSpacing ? actualRow : 0);
		return image.getSubimage(x, y, spriteWidth, spriteHeight);
	}

	public BufferedImage getSubImage(int row, int column) {
		return getSprite(row, column);
	}

	public BufferedImage getImage() { return image; }
	public int getSpriteWidth() { return spriteWidth; }
	public int getSpriteHeight() { return spriteHeight; }
}