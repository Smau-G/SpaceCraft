#!/bin/sh
# art kit -> resources folder of the mod
A=/home/user/art/resources/assets/spacecraft; O=$1/assets/spacecraft
mkdir -p $O/textures/block $O/textures/item $O/textures/entity $O/models/block $O/models/item $O/blockstates
for n in wreck_ scorched_wreck striped_wreck dead_console failing_lamp; do cp $A/textures/block/$n* $O/textures/block/; cp $A/models/block/$n* $O/models/block/; cp $A/models/item/$n* $O/models/item/; cp $A/blockstates/$n* $O/blockstates/; done
for n in hull_ripper star_eater wreck_stowaway raider castaway; do cp $A/textures/entity/$n*.png $O/textures/entity/; cp $A/models/item/$n*_spawn_egg.json $O/models/item/; done
for n in ripper_hook starless_hide motion_tracker; do cp $A/textures/item/$n.png $O/textures/item/; cp $A/models/item/$n.json $O/models/item/; done
