**Added**
- EntityHitboxData#getLength: the length of the mob along its hitbox parts

**Internal**
- Improved javadoc
- Arrows, tridents and llama spit now call MultiPart#hurt (which will call MultiPartEntity#partHurt). 
Other projectiles might be added in the future
