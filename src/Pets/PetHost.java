package Pets;

// PETS: what the Pet Keeper asks of the screen he is on. PlayLevelScreen implements this; the keeper's script finds it among
// the map's listeners (the same way the shop and the story reach the screen).
public interface PetHost {
    // the knight talked to the Pet Keeper: open his shop (eggs and luck). The player is already locked.
    void openPetKeeper();
}