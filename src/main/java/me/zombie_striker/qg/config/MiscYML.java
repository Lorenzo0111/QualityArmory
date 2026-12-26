package me.zombie_striker.qg.config;

import me.zombie_striker.qg.guns.utils.WeaponType;

import java.io.File;

public class MiscYML extends ArmoryYML{

	private WeaponType misctype;

	public MiscYML(File file) {
		super(file);
	}

	public void setMiscType(WeaponType misctype) {
		set("misc-type",misctype.name());
		this.misctype = misctype;
	}
	public void setThrowSpeed(double speed){
		set("throw-speed",speed);
	}

	@Override
	public void verifyAllTagsExist() {
		super.verifyAllTagsExist();
		verify("throw-speed",1.5);
		if (misctype == WeaponType.GRENADES || misctype == WeaponType.SMOKE_GRENADES
				|| misctype == WeaponType.FLASHBANGS || misctype == WeaponType.INCENDARY_GRENADES
				|| misctype == WeaponType.MOLOTOV)
			verify("fuse-time", 5.0);
		if (misctype == WeaponType.SMOKE_GRENADES)
			verify("use-modern-particles", false);
	}
}
