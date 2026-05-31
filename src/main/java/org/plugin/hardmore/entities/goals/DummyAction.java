package org.plugin.hardmore.entities.goals;


public class DummyAction extends AbstractSkill {

    // mobのスキルインスタンスをnullにすることは非効率なのでダミーのスキルを用意している

    public DummyAction() {
        super(null, 0, 0, 0);
    }
}
