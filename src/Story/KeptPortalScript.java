package Story;

import GameObject.Portal;
import Level.Script;
import Level.ScriptState;
import ScriptActions.*;

import java.util.ArrayList;

// STORY: a portal the story keeps shut until its world's quest says it may open. When it is awake it works like
// PortalScript (Travel? Yes / No), and stepping through finishes that world's last quest.
//   new KeptPortalScript()    World 1: the Kept's standing stone west of Brackenford (wakes once Old Maud has spoken)
//   new KeptPortalScript(2)   World 2: the ember grate in The Fracture (wakes once the Baron has fallen)
//   new KeptPortalScript(3)   World 3: the ash-gate in the Hatching Hollow (wakes once the Watcher has fallen)
// StoryDirector.LOCK_WORLD2_PORTAL / LOCK_WORLD3_PORTAL / LOCK_WORLD4_PORTAL = false keep them always open (for testing).
public class KeptPortalScript extends Script {
    private final int portalWorld;   // the world this portal stands in

    public KeptPortalScript() { this(1); }

    public KeptPortalScript(int world) { this.portalWorld = world; }

    // what the portal says when it is awake (a question) and when it is asleep
    private String awake() {
        switch (portalWorld) {
            case 2: return "The ember grate glows white-hot.\nStep through the Fracture?";
            case 3: return "The ash parts like a curtain. Beyond it,\nBrackenford burns. Step through?";
            default: return "The stone hums.\nStep into the past?";
        }
    }

    private String[] asleep() {
        switch (portalWorld) {
            case 2: return new String[] { "A grate of cold embers set into the cracked earth.",
                    "Something holds it shut. The Baron's Hold\nis full of men who want the world to stay as it is." };
            case 3: return new String[] { "Ash, heaped up like a door.",
                    "It will not open while the Watcher\nstill watches over the Hollow." };
            default: return new String[] { "A standing stone, cold and carved with an open eye.",
                    "It does not wake for you. The Kept would know\nhow to wake it." };
        }
    }

    @Override
    public ArrayList<ScriptAction> loadScriptActions() {
        Portal portal = (Portal) getEntity();
        ArrayList<ScriptAction> actions = new ArrayList<>();
        actions.add(new LockPlayerScriptAction());
        actions.add(new ConditionalScriptAction() {{
            // awake: the normal portal question
            addConditionalScriptActionGroup(new ConditionalScriptActionGroup() {{
                addRequirement(new CustomRequirement() {
                    @Override
                    public boolean isRequirementMet() { return StoryDirector.portalOpen(portalWorld); }
                });
                addScriptAction(new TextboxScriptAction() {{
                    addText(awake(), new String[] { "Yes", "No" });
                }});
                addScriptAction(new ConditionalScriptAction() {{
                    addConditionalScriptActionGroup(new ConditionalScriptActionGroup() {{
                        addRequirement(new CustomRequirement() {
                            @Override
                            public boolean isRequirementMet() {
                                Integer selected = getScriptActionOutputManager().getFlagData("TEXTBOX_OPTION_SELECTION");
                                return selected != null && selected == 0;
                            }
                        });
                        addScriptAction(new ScriptAction() {
                            @Override
                            public ScriptState execute() { StoryDirector.onPortalUsed(portalWorld); return ScriptState.COMPLETED; }
                        });
                        addScriptAction(new ChangeMapScriptAction(portal.getTargetMap(), portal.getTargetX(), portal.getTargetY()));
                    }});
                    addConditionalScriptActionGroup(new ConditionalScriptActionGroup() {{
                        addScriptAction(new DoNothingScriptAction());
                    }});
                }});
            }});
            // still asleep
            addConditionalScriptActionGroup(new ConditionalScriptActionGroup() {{
                addScriptAction(new TextboxScriptAction() {{
                    for (String line : asleep()) addText(line);
                }});
            }});
        }});
        actions.add(new UnlockPlayerScriptAction());
        return actions;
    }
}