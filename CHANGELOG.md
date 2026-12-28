# [2.217.0](https://github.com/sarafrika/elimika/compare/v2.216.0...v2.217.0) (2026-12-28)


### Bug Fixes

* **course:** backfill criterion competency links for courses older than the links table ([18787ae](https://github.com/sarafrika/elimika/commit/18787aec50dfff4bf9d4db702da28c228a85317c))


### Features

* **course:** the competency matrix carries each task's instrument and evidence rows ([7d78e47](https://github.com/sarafrika/elimika/commit/7d78e4769a5bc3615ec4fb0e4d0c55f27e2e6415))

# [2.216.0](https://github.com/sarafrika/elimika/compare/v2.215.0...v2.216.0) (2026-12-28)


### Bug Fixes

* **course:** a live course's draft keeps component rules and outcome codes ([775b07b](https://github.com/sarafrika/elimika/commit/775b07bf9506785a515a783e612659d8728ee33e))
* **course:** a live course's draft reads the live course's assessment policy ([c199079](https://github.com/sarafrika/elimika/commit/c199079f897231036f8dd69d2cdc3f755aa3c970))


### Features

* **course:** assessment blueprint, competency matrix, CSV exports and edit changes for the owner ([4db9d7d](https://github.com/sarafrika/elimika/commit/4db9d7d33b0725d61ff5416e7366ae0586514009))
* **course:** lesson plans, and draft counterparts for evaluation writes ([b3f5356](https://github.com/sarafrika/elimika/commit/b3f535680035079f179d437b23d9967399e28b18))

# [2.215.0](https://github.com/sarafrika/elimika/compare/v2.214.0...v2.215.0) (2026-12-28)


### Features

* **course:** the studio's course details fields ([00c9498](https://github.com/sarafrika/elimika/commit/00c94983af3ce172fa6848e50c4acd556baff130))

# [2.214.0](https://github.com/sarafrika/elimika/compare/v2.213.0...v2.214.0) (2026-12-28)


### Features

* **course:** review and submit to a moderator, and the moderator role ([a4b3682](https://github.com/sarafrika/elimika/commit/a4b36823fab8bff71f457e732ec078eb400e0116))

# [2.213.0](https://github.com/sarafrika/elimika/compare/v2.212.0...v2.213.0) (2026-12-25)


### Features

* **course:** criteria added from a competency become rubric criteria linked as evidence ([1060412](https://github.com/sarafrika/elimika/commit/10604128c6ced18f733a3efe06ceace4f0744177))

# [2.212.0](https://github.com/sarafrika/elimika/compare/v2.211.0...v2.212.0) (2026-12-25)


### Features

* **course:** evaluation as master instruments numbered across the course ([37556e7](https://github.com/sarafrika/elimika/commit/37556e7c76e9cc66d7771a07d716e14906da41c6))

# [2.211.0](https://github.com/sarafrika/elimika/compare/v2.210.0...v2.211.0) (2026-12-25)


### Features

* **course:** assessment tasks as the studio builds them ([4a23ed2](https://github.com/sarafrika/elimika/commit/4a23ed2030ca426b83b71389fab7480ca3d716f2))

# [2.210.0](https://github.com/sarafrika/elimika/compare/v2.209.0...v2.210.0) (2026-12-23)


### Features

* **course:** full assessment policy and named simulation scenarios ([711f16b](https://github.com/sarafrika/elimika/commit/711f16b0871d426df70614a39615ce66209c8332))

# [2.209.0](https://github.com/sarafrika/elimika/compare/v2.208.0...v2.209.0) (2026-12-23)


### Bug Fixes

* **course:** a criterion update replaces its observable evidence, master weight and minimum rating as sent ([7925d40](https://github.com/sarafrika/elimika/commit/7925d401e6ef724342849e1860f598d1f3ba8bc7))


### Features

* **course:** assessment structure and task classification: component pass marks and must-pass, equal shares, work rules, task flags and the criterion gate ([7ac33fb](https://github.com/sarafrika/elimika/commit/7ac33fb5e16c0c019ab75a30f72c100c6d718bea))
* **course:** evaluation step: criterion competency links, master weights and minimum ratings, derived task evidence, required sources ([c96a954](https://github.com/sarafrika/elimika/commit/c96a9540bb153dd8fd53dc99d9bceef9f8666d23))
* **course:** outcomes with domain, conditions and standard; competencies at course level serving several outcomes, with codes, coverage and step readiness in the preview ([b6c8fb3](https://github.com/sarafrika/elimika/commit/b6c8fb3fc2009b76dc5bbfa2095b35a53a9d518f))

# [2.208.0](https://github.com/sarafrika/elimika/compare/v2.207.0...v2.208.0) (2026-12-21)


### Bug Fixes

* **course:** default a new line item's mandatory_pass to false and mock the result service's policy dependencies in its unit test ([5f94ebb](https://github.com/sarafrika/elimika/commit/5f94ebbbbc4197aec4781b91602af885de7c827e))
* **course:** mirror a task's first gradebook rubric onto the assignment or quiz, and re-point tasks on a rubric upgrade ([3a2736d](https://github.com/sarafrika/elimika/commit/3a2736d133fc55449089727a70366505b928b73a))
* **course:** validate a line item update on a copy so a taken lesson cell is refused by the rule, not the database ([#290](https://github.com/sarafrika/elimika/issues/290)) ([0b82d4f](https://github.com/sarafrika/elimika/commit/0b82d4f7425a3bf664a93fe2bd17ad8123a5de84))


### Features

* **course:** competency attainment and rubric versions ([#289](https://github.com/sarafrika/elimika/issues/289)) ([7acd4d5](https://github.com/sarafrika/elimika/commit/7acd4d5ed3abc60ee6fa1164faf145b13cb255c7))
* **course:** course assessment policy with an attendance gate, must-pass tasks and reassessment rules ([3825cb0](https://github.com/sarafrika/elimika/commit/3825cb0713319d5bad2eca9d797c7c657c6b522b))
* **course:** preview and validate a course assessment, and simulate a learner through it ([addbea0](https://github.com/sarafrika/elimika/commit/addbea085ef68cd917b00cc2f078443547ae7488))

# [2.207.0](https://github.com/sarafrika/elimika/compare/v2.206.0...v2.207.0) (2026-12-21)


### Features

* **course:** let each lesson task select master-rubric criteria with weights and grade only on those ([#287](https://github.com/sarafrika/elimika/issues/287)) ([83edf1d](https://github.com/sarafrika/elimika/commit/83edf1d26ee983872405b106eea6f9101d3c2ebf))

# [2.206.0](https://github.com/sarafrika/elimika/compare/v2.205.0...v2.206.0) (2026-12-18)


### Features

* **course:** name competencies per course and keep rubrics private to their author ([#286](https://github.com/sarafrika/elimika/issues/286)) ([2a1430f](https://github.com/sarafrika/elimika/commit/2a1430f9b0ee25b1ff2f51f3b76577e311c190e4))

# [2.205.0](https://github.com/sarafrika/elimika/compare/v2.204.1...v2.205.0) (2026-12-18)


### Features

* **course:** link course outcomes to competencies and their rubrics, and limit component rubrics to that master rubric ([#282](https://github.com/sarafrika/elimika/issues/282)) ([8495135](https://github.com/sarafrika/elimika/commit/84951358dafcd15c7dab0c5556677b28792c2bdd))
* **course:** mark assessment work against multiple rubrics per component ([#281](https://github.com/sarafrika/elimika/issues/281)) ([dd00d5d](https://github.com/sarafrika/elimika/commit/dd00d5dacf65a19cc59dc03ea90326c584962509))

## [2.204.1](https://github.com/sarafrika/elimika/compare/v2.204.0...v2.204.1) (2026-12-16)


### Bug Fixes

* **course:** let a training method be priced hourly, daily or both ([#283](https://github.com/sarafrika/elimika/issues/283)) ([f2d506a](https://github.com/sarafrika/elimika/commit/f2d506a0e75638d719f0a39e06f4ade9e02d7b9a))

# [2.204.0](https://github.com/sarafrika/elimika/compare/v2.203.0...v2.204.0) (2026-12-15)


### Features

* **course:** duplicate a course into a new draft course ([#279](https://github.com/sarafrika/elimika/issues/279)) ([adde371](https://github.com/sarafrika/elimika/commit/adde371ae515e51543041ec9df456b2dab05f35e))
* **course:** require approved prerequisite courses before a course is approved ([#280](https://github.com/sarafrika/elimika/issues/280)) ([5ebc7bc](https://github.com/sarafrika/elimika/commit/5ebc7bc857ef7a57bdc6418c9500b7176df47535))

# [2.203.0](https://github.com/sarafrika/elimika/compare/v2.202.0...v2.203.0) (2026-12-03)


### Bug Fixes

* **student:** send the child's gender and parent's phone to Keycloak when setting up child sign-in ([#278](https://github.com/sarafrika/elimika/issues/278)) ([dc45e0b](https://github.com/sarafrika/elimika/commit/dc45e0bd82f04d8c582456d2b20df7fa73401574))


### Features

* **student:** let guardians reset the password of a child's sign-in they set up ([#277](https://github.com/sarafrika/elimika/issues/277)) ([d9c56f0](https://github.com/sarafrika/elimika/commit/d9c56f0e350f52e9a2cd23444b74109817788fbe))

# [2.202.0](https://github.com/sarafrika/elimika/compare/v2.201.0...v2.202.0) (2026-12-02)


### Features

* **student:** let guardians set up email-confirmed sign-in for managed children ([#276](https://github.com/sarafrika/elimika/issues/276)) ([9267f52](https://github.com/sarafrika/elimika/commit/9267f52f2494e61201be9052801225657722acbf))

# [2.201.0](https://github.com/sarafrika/elimika/compare/v2.200.2...v2.201.0) (2026-11-30)


### Features

* **tenancy:** let admins approve, reject or request changes on organisation documents ([#275](https://github.com/sarafrika/elimika/issues/275)) ([859f6b9](https://github.com/sarafrika/elimika/commit/859f6b93bf147e3ad6faa5e6757f44e0e97d228e))

## [2.200.2](https://github.com/sarafrika/elimika/compare/v2.200.1...v2.200.2) (2026-11-27)


### Reverts

* Revert "fix(notifications): send emails to addresses with no account, such as…" ([#274](https://github.com/sarafrika/elimika/issues/274)) ([d992b74](https://github.com/sarafrika/elimika/commit/d992b74bb63ad97c85b11d8159e91a40f477da54))

## [2.200.1](https://github.com/sarafrika/elimika/compare/v2.200.0...v2.200.1) (2026-11-27)


### Bug Fixes

* **notifications:** send emails to addresses with no account, such as guardian invitations ([#272](https://github.com/sarafrika/elimika/issues/272)) ([1a280c7](https://github.com/sarafrika/elimika/commit/1a280c7d21208dd857be632e4dc4eabb02dafe9c))

# [2.200.0](https://github.com/sarafrika/elimika/compare/v2.199.0...v2.200.0) (2026-11-27)


### Features

* **course:** store category interests per user and domain ([#271](https://github.com/sarafrika/elimika/issues/271)) ([8c32b50](https://github.com/sarafrika/elimika/commit/8c32b50116f5e592b9ff3c0314964da15aed69d6))

# [2.199.0](https://github.com/sarafrika/elimika/compare/v2.198.0...v2.199.0) (2026-11-27)


### Features

* **tenancy:** add organisation type and capabilities ([#270](https://github.com/sarafrika/elimika/issues/270)) ([49fd575](https://github.com/sarafrika/elimika/commit/49fd5759dac238a020f44a321a9752352f9971ac))

# [2.198.0](https://github.com/sarafrika/elimika/compare/v2.197.2...v2.198.0) (2026-11-26)


### Features

* **student:** register invited guardians with full details and let guardians add login-less children ([ae04569](https://github.com/sarafrika/elimika/commit/ae04569855543832d3fc6f3647b31763df73e713))

## [2.197.2](https://github.com/sarafrika/elimika/compare/v2.197.1...v2.197.2) (2026-11-23)


### Bug Fixes

* **build:** port exception handler, jackson config and event publication schema to Boot 4 ([8bb90ca](https://github.com/sarafrika/elimika/commit/8bb90ca50dd912b65328ce9b7b526d8b827a4f75))
* **shared:** map Hibernate JSON columns with Jackson 3 and expect ISO timestamps in timetable tests ([58400ac](https://github.com/sarafrika/elimika/commit/58400aca7cd26af19c24c6762d0f7f69c97d1b4d))

## [2.197.1](https://github.com/sarafrika/elimika/compare/v2.197.0...v2.197.1) (2026-11-23)


### Bug Fixes

* accept education training requirement type and name the field on unreadable request values ([c30a0a2](https://github.com/sarafrika/elimika/commit/c30a0a2c6f111d3610491e43cd7bdad5dd8675b6))

# [2.197.0](https://github.com/sarafrika/elimika/compare/v2.196.1...v2.197.0) (2026-11-23)


### Features

* add prerequisite type (none, instructor permission, courses) to courses ([6db7c57](https://github.com/sarafrika/elimika/commit/6db7c57cca42e44a2511eac4a6693f7bf21f7528))

## [2.196.1](https://github.com/sarafrika/elimika/compare/v2.196.0...v2.196.1) (2026-11-20)


### Bug Fixes

* **tenancy:** send phone, dob and gender when creating the default admin in strict Keycloak realms ([6ecb42a](https://github.com/sarafrika/elimika/commit/6ecb42a0718d594b87434df6416af8154b25df2f))

# [2.196.0](https://github.com/sarafrika/elimika/compare/v2.195.2...v2.196.0) (2026-11-20)


### Features

* **tenancy:** bootstrap a default admin per new database and retire it once a real admin signs in ([e8e56d4](https://github.com/sarafrika/elimika/commit/e8e56d420e25f238ae6d9640ea08c47e474bc56a))

## [2.195.2](https://github.com/sarafrika/elimika/compare/v2.195.1...v2.195.2) (2026-11-18)


### Bug Fixes

* **tenancy:** report organisation_user only for org admin affiliations ([48c4d21](https://github.com/sarafrika/elimika/commit/48c4d2144c83a0b3c4b62251b5b0117f8f87abf1))

## [2.195.1](https://github.com/sarafrika/elimika/compare/v2.195.0...v2.195.1) (2026-11-18)


### Bug Fixes

* **coursecreator:** let admins reject a self-registered course creator still in draft ([cc48092](https://github.com/sarafrika/elimika/commit/cc4809204e156d7a0cc7245a4fccf374e6e369cc))

# [2.195.0](https://github.com/sarafrika/elimika/compare/v2.194.4...v2.195.0) (2026-11-16)


### Bug Fixes

* **classes:** let job membership preference be null and read it as any ([77502cb](https://github.com/sarafrika/elimika/commit/77502cb788722efccabd9693d8833ddadcdfb839))


### Features

* **classes:** add job hiring details and accept edits when creating a class from a job ([fd75238](https://github.com/sarafrika/elimika/commit/fd752380baa3acc30dde5b648264038e27085c7a))
* **classes:** book venue and equipment when an organisation creates a class directly ([00c5aeb](https://github.com/sarafrika/elimika/commit/00c5aeb8fc937b3b554f5f59c20c5409bff13ef1))


### Reverts

* **wallet:** restore utility balance for B2C payouts ([834e72d](https://github.com/sarafrika/elimika/commit/834e72d09d0c0406a33fc6be2bb64156fe63ad49))

## [2.194.4](https://github.com/sarafrika/elimika/compare/v2.194.3...v2.194.4) (2026-11-11)


### Bug Fixes

* **wallet:** use working account balance for B2C payouts ([9f3e85b](https://github.com/sarafrika/elimika/commit/9f3e85b0919a86e61d6c2777a470b826a548d7f7))

## [2.194.3](https://github.com/sarafrika/elimika/compare/v2.194.2...v2.194.3) (2026-11-05)


### Bug Fixes

* **commerce:** hold a paid-but-unconfirmed seat until M-Pesa answers, time holds from the latest prompt and backfill late receipts ([423fdf3](https://github.com/sarafrika/elimika/commit/423fdf373a7e15221341f984d6d2ae1efaad04f5))

## [2.194.2](https://github.com/sarafrika/elimika/compare/v2.194.1...v2.194.2) (2026-11-05)


### Bug Fixes

* **commerce:** store only a real M-Pesa receipt, never the STK checkout request id the gateway reports before its callback ([1dd61f2](https://github.com/sarafrika/elimika/commit/1dd61f28369d53fc9996fe1de156af3d4a951b4e))
* **notifications:** render async emails with the app class loader so receipt templates resolve in the packaged jar ([12bda13](https://github.com/sarafrika/elimika/commit/12bda130703721c91c2e2d783d87c0a9d8fa68fa))

## [2.194.1](https://github.com/sarafrika/elimika/compare/v2.194.0...v2.194.1) (2026-11-05)


### Bug Fixes

* **commerce:** load the order behind a verified receipt link without a signed-in caller ([e601dd7](https://github.com/sarafrika/elimika/commit/e601dd7688bb6f7c66386fc0b5a45a5b36dd9618))

# [2.194.0](https://github.com/sarafrika/elimika/compare/v2.193.0...v2.194.0) (2026-11-05)


### Bug Fixes

* **wallet:** fill the instructor leg of sale splits from legacy class sale credits ([4c36294](https://github.com/sarafrika/elimika/commit/4c36294a5940045ce9dc7e66fc3bd15fbc3e115d))


### Features

* **commerce:** add signed no-sign-in receipt PDF links to payment emails ([beb1a05](https://github.com/sarafrika/elimika/commit/beb1a0545a98a8361aa12a106b10ea537e137dd1))
* **commerce:** let buyers download the PDF receipt of a paid order and stamp it with the capture time ([71590bf](https://github.com/sarafrika/elimika/commit/71590bf0b773645396725eca17e6c000a8731b2c))

# [2.193.0](https://github.com/sarafrika/elimika/compare/v2.192.0...v2.193.0) (2026-11-04)


### Features

* **wallet:** give each person separate course creator, instructor and student purses, split existing wallets from their history and pay, withdraw and move money per purse ([8fec60d](https://github.com/sarafrika/elimika/commit/8fec60dc7221fd19f8515865a7def5ea47e47862))
* **wallet:** keep the STUDENT purse spend-only and order the purse migration after main's latest migration ([7bf29fd](https://github.com/sarafrika/elimika/commit/7bf29fdda3e065f0d1784657071f9d7c4dac54c2))
* **wallet:** record each sale line's split per leg on the purchase line at capture and show earners and admins the breakdown ([ff86af6](https://github.com/sarafrika/elimika/commit/ff86af6c3ac2c06973d9c213aa6c2f64caa29813))

# [2.192.0](https://github.com/sarafrika/elimika/compare/v2.191.0...v2.192.0) (2026-11-04)


### Bug Fixes

* **sms:** resolve the admin's name and phone in the controller so code-sending slices load the template service ([4730276](https://github.com/sarafrika/elimika/commit/4730276eb7c086515c8ae0bbc25fa71071cbe6ff))


### Features

* **notifications:** attach a branded PDF receipt to the payment email ([345578f](https://github.com/sarafrika/elimika/commit/345578f20f195ef8af5acc518764506c1526c3fe))
* **sms:** make every system SMS an admin-editable template and text buyers when an unpaid seat is released ([56a4da6](https://github.com/sarafrika/elimika/commit/56a4da6f2f0e0c1874ad7e03edd841bc1d319ad2))

# [2.191.0](https://github.com/sarafrika/elimika/compare/v2.190.2...v2.191.0) (2026-11-04)


### Bug Fixes

* **commerce:** send payment receipts by SMS and email on capture instead of before payment ([0bfc85e](https://github.com/sarafrika/elimika/commit/0bfc85ed087393e3f0d2ce4942e1bd00ff6c214c))


### Features

* **wallet:** show admins a wallet check on each withdrawal and gate batch approval on wallet issues ([d4f0740](https://github.com/sarafrika/elimika/commit/d4f074084cfe0a2d5108684c6f9885d716e55e0a))

## [2.190.2](https://github.com/sarafrika/elimika/compare/v2.190.1...v2.190.2) (2026-11-04)


### Bug Fixes

* **commerce:** confirm M-Pesa payments every 5 seconds, capture each order once and re-check late payments ([0271d08](https://github.com/sarafrika/elimika/commit/0271d081bbed3c6faf77708a22c22cf1080aac03))
* **commerce:** update purchase lines in place so recording a captured order no longer fails ([ff040da](https://github.com/sarafrika/elimika/commit/ff040da488aa8591db99048285925d5c5f0eb277))

## [2.190.1](https://github.com/sarafrika/elimika/compare/v2.190.0...v2.190.1) (2026-11-04)


### Bug Fixes

* **commerce:** record collected M-Pesa payments unless the learner fails the age rules ([5717720](https://github.com/sarafrika/elimika/commit/5717720fd511ddaf685d0c6e8c2bbcbe70a6f3c1))

# [2.190.0](https://github.com/sarafrika/elimika/compare/v2.189.0...v2.190.0) (2026-11-04)


### Bug Fixes

* **commerce:** enrol only on captured orders and release seats held by abandoned ones ([6d1ca8f](https://github.com/sarafrika/elimika/commit/6d1ca8f3892c768afc22e736c1f5dc5aa0df78b7))


### Features

* **wallet:** pay withdrawals through admin-approved payout batches with maker-checker and float checks ([4f95fb6](https://github.com/sarafrika/elimika/commit/4f95fb6cb5612379a12e8643b15cd372d39054bb))

# [2.189.0](https://github.com/sarafrika/elimika/compare/v2.188.0...v2.189.0) (2026-11-04)


### Features

* **commerce:** give orders short Sqids order numbers used as the M-Pesa account reference ([2c286d3](https://github.com/sarafrika/elimika/commit/2c286d3336f17e9ffc3266e143c4adb7e0225aad))

# [2.188.0](https://github.com/sarafrika/elimika/compare/v2.187.0...v2.188.0) (2026-10-28)


### Features

* **course:** add attendance %, remark authors, evidence graders and a programme picker to programme reports ([88ec90b](https://github.com/sarafrika/elimika/commit/88ec90b9067c5f1325980af5c0c6ece085fbe55f))
* **profile:** name the source programme on programme-verified wallet skills ([d78ac90](https://github.com/sarafrika/elimika/commit/d78ac9018c2acfa7144e227ce5a2e2131d70a810))

# [2.187.0](https://github.com/sarafrika/elimika/compare/v2.186.0...v2.187.0) (2026-10-27)


### Features

* **course:** add live programme reports, instructor remarks and class programme progress ([66389a8](https://github.com/sarafrika/elimika/commit/66389a88ed3563de16e39902487f074457f27864))
* **course:** let programme creators set target skills and link rubric criteria to them ([1490b66](https://github.com/sarafrika/elimika/commit/1490b666d7fcb4666fb97b5acd0a4c491da84424))
* **course:** list the programmes whose report the caller may open for a learner ([0768d72](https://github.com/sarafrika/elimika/commit/0768d722d5a646b47ed5441b881281f477ca1aa1))
* **course:** record append-only skill evidence from graded rubric criteria and level learners on the latest ([433a831](https://github.com/sarafrika/elimika/commit/433a8319eecd3c67d746846a9147a065df37a1ac))
* **course:** tell report readers whether they may add a programme remark ([24be3c9](https://github.com/sarafrika/elimika/commit/24be3c9fbbcc8b82f07a7b1d82de701c4e1c3463))
* **course:** weight mandatory programme courses and pass programmes on mark plus all mandatory passed ([1af8e0c](https://github.com/sarafrika/elimika/commit/1af8e0c3a6307635112245219a488b88e5d6c110))
* **profile:** add achieved programme skills to the learner's wallet as verified ([9788f6f](https://github.com/sarafrika/elimika/commit/9788f6fc51ef6f6d76e673a75165d69a3a31c964))
* **skills:** add the admin-edited platform skill level scale ([f2c7ba5](https://github.com/sarafrika/elimika/commit/f2c7ba5410721168526109794df07d9a44273d0f))
* **timetabling:** add excused attendance that is left out of the gradebook attendance average ([d6cbcc7](https://github.com/sarafrika/elimika/commit/d6cbcc71b6a09496442f18e04554a72b722d7cf0))

# [2.186.0](https://github.com/sarafrika/elimika/compare/v2.185.0...v2.186.0) (2026-10-23)


### Features

* **wallet:** tell earners in the payout rules whether withdrawals are switched on ([1ce24e5](https://github.com/sarafrika/elimika/commit/1ce24e53818b3fdbd582b1a8202cf54dd863ce07))

# [2.185.0](https://github.com/sarafrika/elimika/compare/v2.184.0...v2.185.0) (2026-10-22)


### Bug Fixes

* **wallet:** record a withdrawal's money leaving the balance as its own audit event ([c2636b4](https://github.com/sarafrika/elimika/commit/c2636b46b1b76eea396bb0d96a5d83189fcede4b))


### Features

* **wallet:** add the admin payouts queue, approve, reject and check endpoints, summary and payout rules ([c71e3b0](https://github.com/sarafrika/elimika/commit/c71e3b014ea250e51249f760ebc7205b84a852c7))
* **wallet:** let earners read the withdrawal rules ([88b9e27](https://github.com/sarafrika/elimika/commit/88b9e2757fe7d18fb241fb04fa5956cb28f3782c))

# [2.184.0](https://github.com/sarafrika/elimika/compare/v2.183.1...v2.184.0) (2026-10-22)


### Features

* **commerce:** pay mobile-money payouts through the mpesa-service B2C API behind a shared gateway SPI ([e60db91](https://github.com/sarafrika/elimika/commit/e60db914052478df13971fa633ae8dd9b3eaae59))
* **wallet:** withdraw to verified M-Pesa numbers with SMS confirmation, review, second approval, ledgered holds and reversals ([4381612](https://github.com/sarafrika/elimika/commit/43816121e663242ac74df2f172006d6c4a9427cc))

## [2.183.1](https://github.com/sarafrika/elimika/compare/v2.183.0...v2.183.1) (2026-10-22)


### Bug Fixes

* **wallet:** send payout numbers to the UI masked only ([e550041](https://github.com/sarafrika/elimika/commit/e55004162b07cc7111300920ea0d9f910dcafcfc))

# [2.183.0](https://github.com/sarafrika/elimika/compare/v2.182.0...v2.183.0) (2026-10-22)


### Features

* **shared:** send transactional SMS through Celcom Africa and issue hashed, throttled one-time codes ([9e1b2f7](https://github.com/sarafrika/elimika/commit/9e1b2f7b5ddfaf60d301f039083688bba2d32a4b))
* **wallet:** let earners and organisation payout approvers add, verify by SMS code, default and remove M-Pesa payout numbers ([2df3500](https://github.com/sarafrika/elimika/commit/2df350079367f732b5a309c815bd5d63ec7c712a))

# [2.182.0](https://github.com/sarafrika/elimika/compare/v2.181.2...v2.182.0) (2026-10-22)


### Bug Fixes

* **wallet:** open and close each monthly statement by transaction time ([b420cd9](https://github.com/sarafrika/elimika/commit/b420cd90f91205063b04b561e3bdb92c895517f8))


### Features

* **wallet:** add monthly statements for user and organisation wallets ([5307728](https://github.com/sarafrika/elimika/commit/530772849fbe311ae00c59df9330c6972edfd512))
* **wallet:** filter wallet transactions by type and date and download them as CSV ([f1a044c](https://github.com/sarafrika/elimika/commit/f1a044c81a481a07477fb53a24c7e851051c15ba))
* **wallet:** keep an append-only audit trail for user and organisation wallets ([6d029ca](https://github.com/sarafrika/elimika/commit/6d029ca8a257a91eb17c11cc82cf254b85399eef))
* **wallet:** report held and available amounts and withdraw permission on user and organisation balances ([06b63a4](https://github.com/sarafrika/elimika/commit/06b63a449c894353b8288fd210e8702584b6bd56))

## [2.181.2](https://github.com/sarafrika/elimika/compare/v2.181.1...v2.181.2) (2026-10-21)


### Bug Fixes

* **tenancy:** let only school admins operate the school dashboard and manage the school ([8ceda4a](https://github.com/sarafrika/elimika/commit/8ceda4a6cfaa38ce89ebd873e3ef6728c16db82a))

## [2.181.1](https://github.com/sarafrika/elimika/compare/v2.181.0...v2.181.1) (2026-10-20)


### Bug Fixes

* **tenancy:** grant the school staff domain only to admins and members, not learners or trainers ([92e1363](https://github.com/sarafrika/elimika/commit/92e136397a3034fa97c80f720fdfee69631c9092))

# [2.181.0](https://github.com/sarafrika/elimika/compare/v2.180.1...v2.181.0) (2026-10-20)


### Bug Fixes

* **student:** send the guardian's learner list and dashboard in snake_case ([08eb1aa](https://github.com/sarafrika/elimika/commit/08eb1aa0ea9eaf7b1125681cf1964e6f5fe78877))


### Features

* **course:** let a guardian read a linked child's progress report when the link shares academics ([f15e60d](https://github.com/sarafrika/elimika/commit/f15e60db5a6532e522babe323a2f7c9ded10a4f4))

## [2.180.1](https://github.com/sarafrika/elimika/compare/v2.180.0...v2.180.1) (2026-10-20)


### Bug Fixes

* **timetabling:** open and flag overdue reports for sessions that ended outside the reminder window ([1690d39](https://github.com/sarafrika/elimika/commit/1690d3937c7aa1194dab5dcacc17c85e0ba3c764))

# [2.180.0](https://github.com/sarafrika/elimika/compare/v2.179.1...v2.180.0) (2026-10-20)


### Features

* **commerce:** let a guardian buy a class seat for a linked child, judging eligibility and seat holds by the child ([8469325](https://github.com/sarafrika/elimika/commit/8469325961b43f8ec18401449622800a2f895733))
* **payout:** pay a program-only class's creator its courses' average creator share ([705addf](https://github.com/sarafrika/elimika/commit/705addf4b265e72cf29486f82f41fde4c9196596))
* **wallet:** return lifetime shares, fees, sales and transfers with each wallet, summed in the database ([2f49500](https://github.com/sarafrika/elimika/commit/2f495009ee46dc7e927724e6355dc3e98b188f5e))

## [2.179.1](https://github.com/sarafrika/elimika/compare/v2.179.0...v2.179.1) (2026-10-20)


### Bug Fixes

* **timetabling:** freeze the lesson a session taught when its report is submitted so locks apply ([63e0963](https://github.com/sarafrika/elimika/commit/63e0963f65d63fd9b0188c65e1ad3d5e8e896da4))

# [2.179.0](https://github.com/sarafrika/elimika/compare/v2.178.0...v2.179.0) (2026-10-20)


### Features

* **revenue:** record each creator's net share per purchase line and serve their earnings per course ([5f18ada](https://github.com/sarafrika/elimika/commit/5f18ada150f545014b27087be549148cba2a0fa1))

# [2.178.0](https://github.com/sarafrika/elimika/compare/v2.177.0...v2.178.0) (2026-10-20)


### Features

* **timetabling:** record attendance with the rich-text comment in a request body ([55e1a1e](https://github.com/sarafrika/elimika/commit/55e1a1e74919a24e12fe4e78ae8f1db51c2ad982))

# [2.177.0](https://github.com/sarafrika/elimika/compare/v2.176.0...v2.177.0) (2026-10-20)


### Bug Fixes

* **commerce:** charge a class at checkout by its rate basis, matching the catalogue price ([61b0610](https://github.com/sarafrika/elimika/commit/61b06105de6d798f0d167f64e142bc36b9f0d737))
* **commerce:** update a class's catalogue price when its sale price changes ([258a77d](https://github.com/sarafrika/elimika/commit/258a77d8e0f4cd272615bf8553b4b1cd05ebf8f1))
* **timetabling:** name session report criterion and assignment schemas apart from the gradebook's ([d28a793](https://github.com/sarafrika/elimika/commit/d28a793c1086a1a8f8e8ca29a118c64a1fafdb04))


### Features

* **commerce:** list the signed-in buyer's own orders with their items, newest first ([b1aa2b2](https://github.com/sarafrika/elimika/commit/b1aa2b280d76b3be49598c4c52e95db59d5c01cd))
* **payout:** add a dry-run-first admin tool to re-settle past class sales to creators and hiring organisations ([badae9d](https://github.com/sarafrika/elimika/commit/badae9d792122c1c013ea0d92aeaed590ec502c1))
* **wallet:** look up a sale by reference and reverse it once, mirrored in the ledger ([3bf6051](https://github.com/sarafrika/elimika/commit/3bf6051406640e2792121de0e095f92d782e99c6))

# [2.176.0](https://github.com/sarafrika/elimika/compare/v2.175.0...v2.176.0) (2026-10-20)


### Features

* **course:** list a learner's course enrolments for the learner and their school's managers ([b6732f8](https://github.com/sarafrika/elimika/commit/b6732f80c5b5083101790643bcb83b8b20586841))
* **payout:** pay class sales to the creator and the hiring organisation or instructor, each net of their own platform fee ([74af06b](https://github.com/sarafrika/elimika/commit/74af06b2decee3adede86d72990ab290beddeffc))
* **payout:** split each class sale between creator and delivery party with the platform fee charged per earner ([9bb7f39](https://github.com/sarafrika/elimika/commit/9bb7f399777898140a2bd7d10fec85f06fd3ad1e))
* **wallet:** let organisations hold wallets and settle a sale share as the share and its platform fee ([3e2a8a8](https://github.com/sarafrika/elimika/commit/3e2a8a80fbbd6c8492c225d77af2917c6f57b94d))

# [2.175.0](https://github.com/sarafrika/elimika/compare/v2.174.0...v2.175.0) (2026-10-20)


### Bug Fixes

* **notifications:** publish each class and assignment reminder once instead of every minute ([06ab965](https://github.com/sarafrika/elimika/commit/06ab965a63cc0d8fb87ebca449e3c5ced41654d3))


### Features

* **course:** expose lesson performance for session reports and refuse score changes once a report locks ([d73b02f](https://github.com/sarafrika/elimika/commit/d73b02f9fbb0eee8f66752f0a9dc1e24e786bfbb))
* **notifications:** add session report due and overdue notification types ([01d71a7](https://github.com/sarafrika/elimika/commit/01d71a786e6aa1fac3691b525fb0ecf6967b0974))
* **tenancy:** add organisation settings with the session report grace period ([baaa7c5](https://github.com/sarafrika/elimika/commit/baaa7c5c3d535bf9d541fd8ad8e9eb2132df7d72))
* **timetabling:** add mandatory session reports with preview, final submission, grace window, lock, reminders and class report ([28de92a](https://github.com/sarafrika/elimika/commit/28de92ab75da0861390c9446f16e06737aae10af))

# [2.174.0](https://github.com/sarafrika/elimika/compare/v2.173.0...v2.174.0) (2026-10-16)


### Bug Fixes

* **course:** stamp grades and quiz attempts in UTC ([7de6745](https://github.com/sarafrika/elimika/commit/7de67455b349f533beccbf15f39be1ec23b722e1))


### Features

* **course:** add per-course grade bands, the final grade label and instructor feedback on the gradebook ([a896895](https://github.com/sarafrika/elimika/commit/a8968956dcb8bea26d4b947ded71fb23a780e2ed))
* **course:** add the per-learner progress report and derive course progress from graded required items ([a09b53e](https://github.com/sarafrika/elimika/commit/a09b53ef4b2556ae5a41cfa8897c4860825755ef))
* **timetabling:** record lesson topic, remarks, instrument condition and attendance corrections per session ([ef4a59f](https://github.com/sarafrika/elimika/commit/ef4a59fae3f081a9289e346769407749ee1e7aa5))

# [2.173.0](https://github.com/sarafrika/elimika/compare/v2.172.4...v2.173.0) (2026-10-16)


### Bug Fixes

* **booking:** place confirmed bookings only in the booking instructor's own class ([a385505](https://github.com/sarafrika/elimika/commit/a385505aad81c3da40c751220f997c23e3ba61c0))
* **classes:** flush deleted job resources before re-inserting them ([8feb8ed](https://github.com/sarafrika/elimika/commit/8feb8ed67f8fe4d8cbbf2b610a9eeaed7166a731))
* **course:** derive the rubric maximum from its highest level and criteria count ([ec47eb0](https://github.com/sarafrika/elimika/commit/ec47eb0bde727abd88788b43c3ced201e21a16ae))
* **course:** let only the learner's class trainer open a submitted quiz attempt for grading ([9043003](https://github.com/sarafrika/elimika/commit/9043003dee2934c4881b2e7a195e2b09cbc160d8))
* **course:** update rubric rows in place on regrade and keep an append-only history of every grade ([72a3a4d](https://github.com/sarafrika/elimika/commit/72a3a4db2292c5325b18c647ba474a3017eb1939))
* **security:** restrict grading to the learner's class default instructor and record the grader from the token ([057ea45](https://github.com/sarafrika/elimika/commit/057ea457c99f0154ecafc99600f3fcf1da59e3eb))
* **timetabling:** require class ownership on session writes, enrolment of others and learner reads ([115fa19](https://github.com/sarafrika/elimika/commit/115fa191989dedd85f7106f716587da927cd3698))


### Features

* **course:** save incomplete lesson rubric scores as drafts hidden from the learner ([224a02d](https://github.com/sarafrika/elimika/commit/224a02d399c4d4f9d6060b392a08425860aac771))

## [2.172.4](https://github.com/sarafrika/elimika/compare/v2.172.3...v2.172.4) (2026-10-12)


### Bug Fixes

* **security:** check the token issuer only when JWT_ISSUER_URI is set ([0464f59](https://github.com/sarafrika/elimika/commit/0464f59af5e55479c6ba5dd885c9f41d86ccb3df))
* **security:** reject expired, not-yet-valid and foreign-issuer access tokens ([a0f30f3](https://github.com/sarafrika/elimika/commit/a0f30f3221d8882436f4e88b310d1fc91368d9a2))

## [2.172.3](https://github.com/sarafrika/elimika/compare/v2.172.2...v2.172.3) (2026-10-12)


### Performance Improvements

* **admin:** overlap the Keycloak read and index the activity feed ([b468d14](https://github.com/sarafrika/elimika/commit/b468d14e5cb7be470cc7610d79774087130d1824))
* **admin:** read Keycloak admin events once for both dashboard windows ([8b5a8cc](https://github.com/sarafrika/elimika/commit/8b5a8cc5e452ba2a6e0824b0e5fc216e4bee8ea5))
* **classes:** project schedule summaries and batch existence to plain columns ([456db77](https://github.com/sarafrika/elimika/commit/456db77c42e1d53c79c871c6eacc0ef6573fac87))
* **instructor:** aggregate the rating summary in the database ([1dc0e29](https://github.com/sarafrika/elimika/commit/1dc0e29cfdfdddf9c7bf729b8ccdc90db6e39d2b))
* **security:** cache the Keycloak JWK set instead of fetching it per request ([25813ea](https://github.com/sarafrika/elimika/commit/25813ea5006c86b599344095e34ef20df09d7647))
* **timetabling:** read a learner's own class enrolments without the roster ([55a71c5](https://github.com/sarafrika/elimika/commit/55a71c560cad24c01934b00b77e1baab2fef1e86))

## [2.172.2](https://github.com/sarafrika/elimika/compare/v2.172.1...v2.172.2) (2026-10-11)


### Performance Improvements

* **course:** inline course_creator_name on the course detail endpoint ([c9b7252](https://github.com/sarafrika/elimika/commit/c9b7252721fd272572cf92a824602ad1421b30dd))

## [2.172.1](https://github.com/sarafrika/elimika/compare/v2.172.0...v2.172.1) (2026-10-11)


### Performance Improvements

* **classes:** batch templates, progress, approval and pay checks on listings ([569dbce](https://github.com/sarafrika/elimika/commit/569dbcec1f33f1f8f8973085559ac0175d061caf))
* **timetabling:** read a student's scheduled sessions in one query ([30cb847](https://github.com/sarafrika/elimika/commit/30cb8471edef133f7a6d349a8d68d56fc83a770c))

# [2.172.0](https://github.com/sarafrika/elimika/compare/v2.171.2...v2.172.0) (2026-10-11)


### Bug Fixes

* **course:** answer empty open classes and similar for unlisted courses ([d892963](https://github.com/sarafrika/elimika/commit/d892963bcf21bc339700beb1cf6b46759568ec67))
* **enrollment:** map the timestamptz last session of org student performance ([7c36c30](https://github.com/sarafrika/elimika/commit/7c36c303e452c6632d575c824cca5b7348e29907))
* **revenue:** bind a null payment status filter as text in sales queries ([e6d0792](https://github.com/sarafrika/elimika/commit/e6d0792afbc5f5e9fb164d178c5ef636fdf96b0d))


### Features

* **classes:** batch-read the schedules of many classes ([01cdde6](https://github.com/sarafrika/elimika/commit/01cdde635cf3e585d80d9b7751893b4f2e00cd75))
* **course:** batch-read the lessons of many courses ([3924f7c](https://github.com/sarafrika/elimika/commit/3924f7c270d9644a998c4915985dec3b70d49024))
* **timetabling:** filter enrolment search by class_definition_uuid_in ([5b847d0](https://github.com/sarafrika/elimika/commit/5b847d0ef6debf374ecee7ba664a3f00b4537410))


### Performance Improvements

* **classes:** return course and program titles on class listings ([9de7f2e](https://github.com/sarafrika/elimika/commit/9de7f2e8ebcab789dd474fd2cadc7472480552f6))

## [2.171.2](https://github.com/sarafrika/elimika/compare/v2.171.1...v2.171.2) (2026-10-11)


### Performance Improvements

* **catalogue:** batch price lookups in catalogue search ([5088863](https://github.com/sarafrika/elimika/commit/5088863228b75869850f227bd418362d29cabb80))

## [2.171.1](https://github.com/sarafrika/elimika/compare/v2.171.0...v2.171.1) (2026-10-10)


### Bug Fixes

* **notifications:** link class and assignment reminders to role dashboards ([1bd9dd0](https://github.com/sarafrika/elimika/commit/1bd9dd026fef6d5315eab513ffb7602b57eee92b))
* **notifications:** send payment receipts to the wallet or billing page ([98374f0](https://github.com/sarafrika/elimika/commit/98374f089a6f32223d52f12d2e225d332748fa77))

# [2.171.0](https://github.com/sarafrika/elimika/compare/v2.170.0...v2.171.0) (2026-10-10)


### Features

* **classes:** batch-read assessment schedules for many classes ([2ac9c4f](https://github.com/sarafrika/elimika/commit/2ac9c4f942068bb5f626e2411e391c31b91b1716))
* **resourcing:** read every org resource calendar in one request ([15cfcf3](https://github.com/sarafrika/elimika/commit/15cfcf356c0445dfda77be9d2622e4002795941d))

# [2.170.0](https://github.com/sarafrika/elimika/compare/v2.169.0...v2.170.0) (2026-10-10)


### Features

* **classes:** add GET /api/v1/classes/batch lookup with course, instructor and seats ([07d954e](https://github.com/sarafrika/elimika/commit/07d954e1da01f9370cb25e36e9096f47b0a1b08b))
* **course:** add lesson count, rating summary and creator name to course list items ([bcf632c](https://github.com/sarafrika/elimika/commit/bcf632c55ee0ab13a87fe168b12a257a2eccd038))
* **course:** batch learner progress and submitted-assessment lookups ([ead6906](https://github.com/sarafrika/elimika/commit/ead6906e22bf68d49ddb2fa0700213e99189d8e3))
* **enrollment:** add student course-overview composite endpoint ([6281bb1](https://github.com/sarafrika/elimika/commit/6281bb18dbaec78e78ffde2e9a10fa374a83d069))
* **spi:** add batch class snapshot and course name lookups ([02a6c5f](https://github.com/sarafrika/elimika/commit/02a6c5f4c99d5a4187e982776e657394df9c23a9))
* **timetabling:** add GET /api/v1/timetable/organisations/{uuid} range endpoint ([a95834d](https://github.com/sarafrika/elimika/commit/a95834de0618d894287185993254bd28cbc98fb9))
* **timetabling:** count active enrolments for many classes in one query ([c813a0e](https://github.com/sarafrika/elimika/commit/c813a0ed9d9756d48d439800addbd6b1e991a797))
* **timetabling:** look up a learner's next session per class in one query ([98c380f](https://github.com/sarafrika/elimika/commit/98c380fdeb443de2d602056c0108acb0fe716cff))
* **timetabling:** query an organisation's sessions in a date range in one statement ([fb12883](https://github.com/sarafrika/elimika/commit/fb12883752c2b5eae025569c66b8d0a5f89cc28a))


### Performance Improvements

* **catalogue:** attach class and course titles to catalogue items ([ffa3fa9](https://github.com/sarafrika/elimika/commit/ffa3fa9ce24c6e6f9ec444b12bcb8d93d7d91627))
* **course:** batch list-item category uuids instead of lazy-loading per row ([10ce66b](https://github.com/sarafrika/elimika/commit/10ce66b7dd33cefc6faef0f4fe6a0c2e2c87d31b))
* **db:** index class timetables, unseen popups and applicant lookups ([e879095](https://github.com/sarafrika/elimika/commit/e8790958a10003fc75fc93343b4cf8a6f5b4ea74))

# [2.169.0](https://github.com/sarafrika/elimika/compare/v2.168.2...v2.169.0) (2026-10-09)


### Features

* **bootstrap:** add GET /api/v1/me/bootstrap session bootstrap ([cb96e5a](https://github.com/sarafrika/elimika/commit/cb96e5ab847facb8cae61ca09ba2e30fd9c275cc))
* **notifications:** count unread badges for every domain in one query ([f38af72](https://github.com/sarafrika/elimika/commit/f38af72db9363865c1bbb29f8eeef4d48e98a146))
* **tenancy:** expose the users/me record through a profile lookup spi ([c4d57d9](https://github.com/sarafrika/elimika/commit/c4d57d9d818e4077ecc1470c36292a5341a7483d))
* **wallet:** add a lock-free read-only balance summary ([b4783a7](https://github.com/sarafrika/elimika/commit/b4783a703b85f74355205cdbdd129fe8aae9fd2b))

## [2.168.2](https://github.com/sarafrika/elimika/compare/v2.168.1...v2.168.2) (2026-10-09)


### Bug Fixes

* **files:** keep legacy media private and bound variant generation ([5d51a84](https://github.com/sarafrika/elimika/commit/5d51a84b5c816a5e30953e7d68452d454a2cb5da))

## [2.168.1](https://github.com/sarafrika/elimika/compare/v2.168.0...v2.168.1) (2026-10-09)


### Bug Fixes

* **course:** answer signed-in prospects with an empty payload instead of 404 ([0b53ce2](https://github.com/sarafrika/elimika/commit/0b53ce22125e2d964a50d32fda2eddf5a09a57f3))
* **media:** clear course media references whose files are missing ([d48bf3f](https://github.com/sarafrika/elimika/commit/d48bf3fcd5b8d4ad8588d9161d0a63517dc00d2c))

# [2.168.0](https://github.com/sarafrika/elimika/compare/v2.167.1...v2.168.0) (2026-10-09)


### Bug Fixes

* **profile:** accept instructor_uuid_in and course_creator_uuid_in in profile bridges ([6ed1634](https://github.com/sarafrika/elimika/commit/6ed163456ae0400befa41e36f405c2f958142f75))
* **recommend:** publish recommendation thumbnails as file URLs ([7e78e54](https://github.com/sarafrika/elimika/commit/7e78e54c34fbcdfc1bd9295a67ecdcb05880beb5))


### Features

* **notifications:** add bulk popup_seen action for listed or all unseen popups ([57e459f](https://github.com/sarafrika/elimika/commit/57e459f0f47c4d243321ce57e440c32309418385))
* **perf:** add perf_rum_event table and repository with percentile summary ([515c303](https://github.com/sarafrika/elimika/commit/515c30322b3ca18ed3c6a4a8cf1e07ffd48a0179))
* **perf:** add RUM ingest, admin percentile summary and 30-day retention job ([8100dc1](https://github.com/sarafrika/elimika/commit/8100dc1b452e02d14560740a48f783a780d74674))


### Performance Improvements

* **security:** make the bearer API filter chain stateless ([5f0b6b6](https://github.com/sarafrika/elimika/commit/5f0b6b6efe450ac69f3d602140574e21bc24b128))

## [2.167.1](https://github.com/sarafrika/elimika/compare/v2.167.0...v2.167.1) (2026-10-08)


### Performance Improvements

* **storage:** serve files with public immutable caching, ETag and resized variants ([81a3d4d](https://github.com/sarafrika/elimika/commit/81a3d4de63f4ab0ed8b4000875e181b0d21f2aaf))

# [2.167.0](https://github.com/sarafrika/elimika/compare/v2.166.0...v2.167.0) (2026-10-08)


### Features

* **shared:** accept only E.164 phone numbers via libphonenumber and normalise stored numbers ([4977073](https://github.com/sarafrika/elimika/commit/4977073902e0d2cc023090056df784b645b1e9bd))

# [2.166.0](https://github.com/sarafrika/elimika/compare/v2.165.0...v2.166.0) (2026-10-08)


### Features

* **course:** generalise learner groups into age groups that instructors and organisations can save ([431a3ba](https://github.com/sarafrika/elimika/commit/431a3ba290856dbb6deacdb896183f7a94834b43))

# [2.165.0](https://github.com/sarafrika/elimika/compare/v2.164.0...v2.165.0) (2026-10-08)


### Features

* **course:** add apply-to-train catalogue over courses and programs ([a7ca57a](https://github.com/sarafrika/elimika/commit/a7ca57a09285bb995c511580d6d3a9f08660adc1))
* **course:** add learner groups and lesson plans to instructor training applications ([63f81ae](https://github.com/sarafrika/elimika/commit/63f81ae1ec89602319435f9ba9873059a719f9ed))
* **course:** drop session rates from rate cards and retire the per-session basis ([04fed0f](https://github.com/sarafrika/elimika/commit/04fed0f6d707dbe8d2315f16be6d3a1baca392b1))
* **search:** index lesson, requirement, skill and age-band fields on courses and programs ([d971d04](https://github.com/sarafrika/elimika/commit/d971d0425600b381f5c862a8d488f36b542d5ea6))

# [2.164.0](https://github.com/sarafrika/elimika/compare/v2.163.0...v2.164.0) (2026-10-08)


### Bug Fixes

* **infra:** move the SES MAIL FROM to bounce.sarafrika.com and stop emitting a duplicate DMARC record ([17992fd](https://github.com/sarafrika/elimika/commit/17992fd7b2efe0d32055d2af094a9bb7a1fbd967))
* **notifications:** keep image alt text such as Sarafrika in the plain-text part of emails ([48a30cf](https://github.com/sarafrika/elimika/commit/48a30cfcc94a2ddbe173da2f3aa3dcac6b91d2b0))
* **notifications:** render assignment due and submission emails and test every email template in CI ([de29b22](https://github.com/sarafrika/elimika/commit/de29b2218eb09014549dc0c3d59f8d319c3c305d))


### Features

* **notifications:** let platform admins send sample copies of every email to a test address ([297bf9b](https://github.com/sarafrika/elimika/commit/297bf9b54e204da9ca77c538236cba9d817860be))
* **notifications:** redesign every email on a shared branded layout with PNG logos, plain-text parts and staging links on dev ([f7d3fea](https://github.com/sarafrika/elimika/commit/f7d3fea611e3453416c19f879c88394a2bd61217))
* **shared:** validate phone numbers with libphonenumber and persist them in E.164 across users, guardians, branches and Keycloak ([f00fbdb](https://github.com/sarafrika/elimika/commit/f00fbdbd47f1df461018ca2ce411629fb0ac8ceb))

# [2.163.0](https://github.com/sarafrika/elimika/compare/v2.162.0...v2.163.0) (2026-10-08)


### Features

* **instructor:** keep admin_verified in step with generic instructor domain moderation ([594743d](https://github.com/sarafrika/elimika/commit/594743dbe3e3fb43af104b5bc9ae319b019f5a5a))
* **onboarding:** add one onboarding API for every domain built from per-module step providers ([e936262](https://github.com/sarafrika/elimika/commit/e9362623c5f80dff2434dd1fd0746204614ff658))
* **tenancy:** record onboarding submission on domain mappings, filter the admin queue by it and publish generic moderation decisions ([e7ddd3d](https://github.com/sarafrika/elimika/commit/e7ddd3d26295e6422bbe89540d96d3bcabef4e8b))

# [2.162.0](https://github.com/sarafrika/elimika/compare/v2.161.0...v2.162.0) (2026-10-06)


### Bug Fixes

* **profile:** resolve domain security lazily to break the bean cycle through the instructor lookup ([4df6ce6](https://github.com/sarafrika/elimika/commit/4df6ce6e6e200e346004eb2065b8e3642329d3a3))


### Features

* **profile:** add user-owned professional profile and skills wallet module with self, viewer and admin APIs ([241c622](https://github.com/sarafrika/elimika/commit/241c622a7b9ebfd58dbb44561371c1dc69131140))

# [2.161.0](https://github.com/sarafrika/elimika/compare/v2.160.2...v2.161.0) (2026-10-06)


### Features

* **notifications:** add guardian link invitation and established notification types with email templates ([e035b5d](https://github.com/sarafrika/elimika/commit/e035b5d6824f702654d4a0da26996a20985ef14a))
* **student:** add student guardian status, resend and invitation claim endpoints ([140f10c](https://github.com/sarafrika/elimika/commit/140f10ca7c8af07b74a2ba8d657660a71aaf65dc))
* **student:** link or invite the guardians a student names during onboarding ([2bb2603](https://github.com/sarafrika/elimika/commit/2bb2603a46bf1f06eaf9324255a1cef14866c593))
* **tenancy:** expose a guardian account SPI that registers invited guardians without self-registration ([5b01284](https://github.com/sarafrika/elimika/commit/5b0128435384d376854bff1ebdcaf9ee622b42e9))

## [2.160.2](https://github.com/sarafrika/elimika/compare/v2.160.1...v2.160.2) (2026-10-06)


### Bug Fixes

* **docker:** install curl in the Java 25 runtime image so the compose healthcheck can probe actuator ([25c8df7](https://github.com/sarafrika/elimika/commit/25c8df74d51547819aa20bcade8f87bc5eeefecc))

## [2.160.1](https://github.com/sarafrika/elimika/compare/v2.160.0...v2.160.1) (2026-10-06)


### Bug Fixes

* **tenancy:** stop parents self-registering so they only gain access through student guardian details ([11861ca](https://github.com/sarafrika/elimika/commit/11861ca9d5a5898b0962644a484a2d8f8b7faec9))

# [2.160.0](https://github.com/sarafrika/elimika/compare/v2.159.0...v2.160.0) (2026-10-06)


### Bug Fixes

* **authentication:** fall back to the backend Keycloak client when no separate admin client is configured ([9bdae1d](https://github.com/sarafrika/elimika/commit/9bdae1d244f35ae5ab1604c865396f7734636189))
* **course:** exclude inactive assessments from final grades and remap quiz and assignment links across course drafts and restores ([7e67e82](https://github.com/sarafrika/elimika/commit/7e67e82d2db478aa6f264bef9b77effff4838b0c))
* **docker:** probe actuator liveness in the backend healthcheck and enable health probes ([eec8b9f](https://github.com/sarafrika/elimika/commit/eec8b9fcc5d6aa59f506e2f0fbf92550b8e464b2))
* **tenancy:** let students and parents in without admin approval and release any held pending ([94de1be](https://github.com/sarafrika/elimika/commit/94de1bea46a6cd52b1fe840d0b7b0cb9fc9e7658))
* **tracking:** move request audit off the request path into a bounded queue with a batched background writer ([8b4c77a](https://github.com/sarafrika/elimika/commit/8b4c77a277a57ffcad29d6c9b74dd4425cc963be))
* **tracking:** retry request audit batches without stale user uuids instead of dropping the whole batch ([3e4df91](https://github.com/sarafrika/elimika/commit/3e4df91bd6c1e326006e269131c6055bcb04e06e))


### Features

* **course:** add course and program codes and pass marks, program media uploads, a 100% assessment weight rule at go-live and optional course duration ([17afa0f](https://github.com/sarafrika/elimika/commit/17afa0fd6726fbe504bc86967767699793f3c5ac))
* **course:** add per-lesson evaluation plans, lesson-based attendance grading, standard rubric levels and pass/fail course results ([6866c0a](https://github.com/sarafrika/elimika/commit/6866c0ac15ca02fb807b3a967a350ce3448f1b44))
* **course:** add weighted program assessments linked to course components with computed program grades and results ([6ae5597](https://github.com/sarafrika/elimika/commit/6ae5597cf8037b51d5977449a9a9b43008a36d78))
* **coursecreator:** add course creator onboarding with category choices, a seven-tab skills wallet and moderation tied to domain approval ([113e30a](https://github.com/sarafrika/elimika/commit/113e30a614043724bad657ffbc5e78bc4bdd71a7))
* **tenancy:** add Elimika-led self-registration that creates the Keycloak account and holds the chosen domain for approval ([af55b08](https://github.com/sarafrika/elimika/commit/af55b0841b1bbf143136c0305016c2880d81be32))
* **tenancy:** add the admin registration queue, domain moderation and approval notifications ([bf8420a](https://github.com/sarafrika/elimika/commit/bf8420ae4f4a1ff62b094e74db2edafda0374029))
* **tenancy:** gate domain access on platform admin approval and expose the caller's account status ([b820a69](https://github.com/sarafrika/elimika/commit/b820a69f0ef77c15a5578ac1b2120a544761d849))


### Performance Improvements

* **datasource:** tune the Hikari pool with a 3s acquire timeout, 20 connections and leak detection, overridable by env ([f4fe411](https://github.com/sarafrika/elimika/commit/f4fe411da77d34cf6b77ae3f76d8fcb27a517e67))
* **jpa:** disable open-in-view and keep lazy reads for commerce access and wallet transactions inside a session ([7a6c60f](https://github.com/sarafrika/elimika/commit/7a6c60fd83f64439ad1757a8180b4f6859b16e4a))
* **server:** bound Tomcat threads and accept queue and answer database pool timeouts with 503 and Retry-After ([bcbc039](https://github.com/sarafrika/elimika/commit/bcbc0392c1b42cb319eb382f3d00e4eb59cf6cf3))

# [2.159.0](https://github.com/sarafrika/elimika/compare/v2.158.1...v2.159.0) (2026-10-01)


### Bug Fixes

* **course:** stop duplicate training requirements from re-submitted draft edits, dedupe existing rows and add a unique guard ([3152a8b](https://github.com/sarafrika/elimika/commit/3152a8be64dc0106bd8c72d96b3a8bfcd9465bae))


### Features

* **course:** add public GET /courses/{uuid}/open-classes and class-fee price_from and open_class_count on catalogue cards ([25a9894](https://github.com/sarafrika/elimika/commit/25a9894ffeb0d9339ff8f88e346834d69e7b8c10))
* **course:** replace open-class seat counts with an OPEN/FEW_LEFT/FULL availability band and keep full classes out of price_from and open_class_count ([cb25573](https://github.com/sarafrika/elimika/commit/cb25573fb6f5d732f03969896ed54242c9ced9e1))

## [2.158.1](https://github.com/sarafrika/elimika/compare/v2.158.0...v2.158.1) (2026-10-01)


### Bug Fixes

* **course:** return catalogue descriptions as plain text instead of raw rich-text markup ([bde473a](https://github.com/sarafrika/elimika/commit/bde473a13a0ece71e9d81aab2cbcd1e0babe60be))

# [2.158.0](https://github.com/sarafrika/elimika/compare/v2.157.0...v2.158.0) (2026-10-01)


### Bug Fixes

* **classes:** apply class listing filters without q by browsing the classes index instead of dropping them ([1b37ef2](https://github.com/sarafrika/elimika/commit/1b37ef2daebec531b91b1e4c46e7d7dc68194764))
* **classes:** keep a class's or marketplace job's own coordinates over its branch pin, falling back to the branch only when it has none ([0463a31](https://github.com/sarafrika/elimika/commit/0463a317ccc8077e7e79168d09028cbd61d01523))
* **course:** give the catalogue search its own operation id so it no longer clashes with the commerce catalogue search ([9492449](https://github.com/sarafrika/elimika/commit/9492449d7db260504de9127c33faf8fbf6fcac8f))
* **course:** grant organisation course-content reads to staff only, not to the organisation's learners ([32061b4](https://github.com/sarafrika/elimika/commit/32061b46d00d3f35b751f5256d2a760ef1804257))
* **course:** stop serving the prospect course summary for drafts and shadow drafts ([28e9ceb](https://github.com/sarafrika/elimika/commit/28e9ceb284a332f1091b68ee9a27e6e13fa19c42))
* **onboarding:** let adults onboard as students and route only under-18 invitees to guardian consent ([ca22bb2](https://github.com/sarafrika/elimika/commit/ca22bb247ffac5db0bfd07df8c1af765dd61d228))
* **search:** reject removed _like/_startswith/_endswith keys with one 400 on every GET listing and on the search-index path ([02d2a24](https://github.com/sarafrika/elimika/commit/02d2a24b81494cabaaf14336a57439e86dd546eb))
* **student:** switch the guardian link request and response to snake_case JSON, accepting camelCase input for one release ([f1c2f6d](https://github.com/sarafrika/elimika/commit/f1c2f6df1c67761d3b53a412b99a7bdb7e3c3d63))


### Features

* **classes:** count active public classes per course in one grouped lookup ([6c77e98](https://github.com/sarafrika/elimika/commit/6c77e981eca33f9c7c994e535665dcaaeeaf48e2))
* **course:** add catalogue card, level, rating and popularity fields to the programs index (schema v2) ([f4ebe89](https://github.com/sarafrika/elimika/commit/f4ebe895cff250ba6b982499f173120506e6acdd))
* **course:** add the public catalogue search across courses and programmes with disjunctive facets ([1755288](https://github.com/sarafrika/elimika/commit/1755288ff3c34485344126e2615e899229932cd3))
* **course:** allow anonymous reads of public courses, their prerequisites and skills without revenue terms ([9eb6d61](https://github.com/sarafrika/elimika/commit/9eb6d6157a7ef4bed2153ab938b6a2ff4c713976))
* **course:** search the admin pending-programs queue with q through the programs index ([4b2f2ed](https://github.com/sarafrika/elimika/commit/4b2f2ed6950ac51d9a6c5e016b0356284e30d8de))
* **instructor:** add rating_avg and review_count to instructor list and search rows from one aggregate query per page ([d817808](https://github.com/sarafrika/elimika/commit/d81780898a027ee51566e27804f050abe4bab93a))
* **local:** add a self-contained local stack with Keycloak realm, seed and search/permission smoke suite ([9861acb](https://github.com/sarafrika/elimika/commit/9861acba3c798e723f5afebe1267ecc4dbc2961b))
* **search:** add a sorted, offset-paged federated search to the search gateway ([03003c6](https://github.com/sarafrika/elimika/commit/03003c6e755922cebd1bddcfbc61ab3373cf0525))
* **search:** add course and lesson context to global search hits for course content and classes ([6f50cbc](https://github.com/sarafrika/elimika/commit/6f50cbc452756880f6491e690d1a3fc6a81a1996))
* **search:** apply skill names and aliases as Meilisearch synonyms on courses, jobs and instructors with a refresh on taxonomy changes ([d9eafd4](https://github.com/sarafrika/elimika/commit/d9eafd4e5b03f6e96b55834becc3738ce6e95535))
* **search:** retry startup ensure-index with exponential backoff per index and give admin calls a longer read timeout ([464c07f](https://github.com/sarafrika/elimika/commit/464c07f456b155ea9de640d39b841e49d30ba7ff))
* **tenancy:** add rate-limited exact user number lookup for wallet transfer recipients ([5082e46](https://github.com/sarafrika/elimika/commit/5082e463abff0d960cfbc198c73d7012ae29642b))


### Performance Improvements

* **classes:** resolve branch names and pins for search indexing with one batch tenancy lookup ([f38dfca](https://github.com/sarafrika/elimika/commit/f38dfcab80d8e27e313dc063244c73f93caff6c9))

# [2.157.0](https://github.com/sarafrika/elimika/compare/v2.156.0...v2.157.0) (2026-09-30)


### Features

* **classes:** add rules-v1 job matching for instructors and organisation candidate suggestions with reverse eligibility ([dc116c7](https://github.com/sarafrika/elimika/commit/dc116c7bc331465320c8cb5e11189cb65a76a50d))

# [2.156.0](https://github.com/sarafrika/elimika/compare/v2.155.0...v2.156.0) (2026-09-30)


### Features

* **course:** replace the course recommender with relational rules-v2 ranking, similar courses and offline evaluation ([b8ccefd](https://github.com/sarafrika/elimika/commit/b8ccefdad7ad458afd0c2698eb03342384bb4e29))
* **search:** add near-me search for instructors, classes and marketplace jobs with owner opt-in, rounded _geo and distance bands ([47fff9c](https://github.com/sarafrika/elimika/commit/47fff9c7b23257307f04cbbd2a2466af69180c1c))
* **student:** add learner skill goals and a learner profile SPI with tenancy-computed age and guardian academic scope ([e21d279](https://github.com/sarafrika/elimika/commit/e21d2794a2ec147b240f8f578fc9d858a734d1b2))
* **timetabling:** add learner affiliation lookup from class enrolments and organisation memberships ([e478381](https://github.com/sarafrika/elimika/commit/e478381d7dbf028011b35b55ea19f06997de0441))

# [2.155.0](https://github.com/sarafrika/elimika/compare/v2.154.0...v2.155.0) (2026-09-30)


### Features

* **course:** add editable course prerequisites with cycle checks, program backfill and draft promotion ([69aa112](https://github.com/sarafrika/elimika/commit/69aa11277effc1a2e9ed018bafa965e8a3a37b2c))
* **course:** add nightly course learning stats and minor-aware co-enrolment feature tables ([7dca062](https://github.com/sarafrika/elimika/commit/7dca062334bbd333a091ab06ca871cd1b14494cf))
* **search:** add course_content index, in-course search endpoint and global search type ([8c0a59c](https://github.com/sarafrika/elimika/commit/8c0a59c071da6aa7b9009919a1c6c7156b2305b2))
* **search:** add geo radius filter, distance sort, ranking score and matching strategy to the search contract ([06b8618](https://github.com/sarafrika/elimika/commit/06b8618007ac19fa3e82537d973da53505942583))
* **search:** index course completion, popularity, bayesian rating, level, prerequisites and age band ([17d1f43](https://github.com/sarafrika/elimika/commit/17d1f4378b1f5bc72245a77aa9107ca7e30e75b4))
* **skills:** add admin-curated skills taxonomy with owner tagging of courses and marketplace jobs ([cd4729a](https://github.com/sarafrika/elimika/commit/cd4729a5fbbd461cd695562a919e27bcb4b96b9b))
* **tenancy:** let organisation managers search their roster by member email ([04dae84](https://github.com/sarafrika/elimika/commit/04dae848567e16d02e30a34208fcb9428871e6c1))
* **tracking:** record discovery impressions, clicks and dismissals with 180-day retention ([db62220](https://github.com/sarafrika/elimika/commit/db6222087e3d3c9436e38c8a260a6aef0e0009e3))
* **tracking:** redact historical request_audit_log query strings with a Java Flyway migration ([43ce8b2](https://github.com/sarafrika/elimika/commit/43ce8b29a39d7fb13278f3c46f5c93a0b8f85177))

# [2.154.0](https://github.com/sarafrika/elimika/compare/v2.153.0...v2.154.0) (2026-09-29)


### Features

* **search:** add globalSearch and searchByType operationIds and document the type filter map ([0c777c9](https://github.com/sarafrika/elimika/commit/0c777c93452bc4818b82208a2f3205dfa2024551))
* **shared:** answer 503 Search is unavailable whenever a q request cannot be served by search ([3e7c490](https://github.com/sarafrika/elimika/commit/3e7c49067a6cbb86e14806e8d95088ea744b3cd3))
* **timetabling:** search instructor-student rosters through the people index scoped to roster users ([b58fcd3](https://github.com/sarafrika/elimika/commit/b58fcd353a0ac69ad3b3f62df662f65ac26536e0))

# [2.153.0](https://github.com/sarafrika/elimika/compare/v2.152.0...v2.153.0) (2026-09-29)


### Bug Fixes

* **admin:** page admin and admin-eligible user lists in the database ([8e22860](https://github.com/sarafrika/elimika/commit/8e2286058e8b44850f785171bb30313fe42e5332))
* **classes:** apply class search filters in the database fallback of q listings ([c10b312](https://github.com/sarafrika/elimika/commit/c10b312b54cb786974fea21964b72dba6bb5d85d))
* **classes:** keep the public sale price sortable on class listings and their search path ([f8c3d9d](https://github.com/sarafrika/elimika/commit/f8c3d9df14583a041a0ab6a8a99890a1aee51dda))
* **classes:** scope class listings to active public classes unless the caller staffs, teaches or studies in them ([2f417ba](https://github.com/sarafrika/elimika/commit/2f417ba70debc3c8af1c57507810a63e574c3d13))
* **commerce:** show hidden or inactive catalogue entries to platform admins only ([c5f4012](https://github.com/sarafrika/elimika/commit/c5f40124d1f2831877a135a8324217f3cde5a472))
* **config:** restrict system configuration writes to platform admins ([88c8fe5](https://github.com/sarafrika/elimika/commit/88c8fe54dbaf50c5b00c405dfb881d1413a63246))
* **coursecreator:** restrict course creator certification, membership and education reads to credential readers ([3669374](https://github.com/sarafrika/elimika/commit/3669374362159c496cfb83305e37827652bf0d6c))
* **course:** ignore course_creator_uuid on course and program updates so ownership never changes ([39e08b0](https://github.com/sarafrika/elimika/commit/39e08b068e0a3a800e361f875eb828e7ec955496))
* **course:** list the courses an instructor may deliver on the instructor courses endpoint ([6aefc3d](https://github.com/sarafrika/elimika/commit/6aefc3d6b529a53b9b3273e5f9cb15340432fc13))
* **course:** restrict course recommendations to the caller and the approved catalogue ([32022f6](https://github.com/sarafrika/elimika/commit/32022f60370924a527c9c0180bffbf822f320ed9))
* **course:** scope course listings and course reads to what the caller may see ([19b2cd4](https://github.com/sarafrika/elimika/commit/19b2cd448a7ca3c61abe07a68bb0ed0df48f9ef4))
* **instructor:** apply one visibility rule to database and search instructor listings ([acb8494](https://github.com/sarafrika/elimika/commit/acb8494478d6bb6a83ca6392d4955356c5688eb9))
* **marketplace:** show non-open jobs only to admins and the posting organisation's staff ([83dd7f7](https://github.com/sarafrika/elimika/commit/83dd7f79b1b4bf109a3ccef474a7b41a5bb44f00))
* **persistence:** convert enum columns to varchar with CHECK constraints and map gender and document status through converters ([a4667f9](https://github.com/sarafrika/elimika/commit/a4667f9958b114f18ca72940ed355740bec9d9d3))
* **profiles:** keep full coordinate precision on the caller's own profile in list and search rows ([7b1b185](https://github.com/sarafrika/elimika/commit/7b1b1851b38ded01ddbeeb45e1cbba619ab71679))
* **profiles:** round instructor and course creator coordinates to town level outside owner and admin single-profile reads ([8befb50](https://github.com/sarafrika/elimika/commit/8befb5092bbfea56ea8887e2664dd3c0865c4725))
* **program:** backfill publish status for programs published under the old flow and gate the catalogue on it ([80f3fdc](https://github.com/sarafrika/elimika/commit/80f3fdcf7bf04c11d151f70169776713f7b30465))
* **program:** hide draft and unapproved programs from single-program reads outside admins, owners, enrolled learners and approved trainers ([05c7a60](https://github.com/sarafrika/elimika/commit/05c7a60b454e6500c74ee2fa83baf93366fdfd6e))
* **program:** publish, unpublish and archive programs through the course lifecycle and ignore client lifecycle fields ([e47b973](https://github.com/sarafrika/elimika/commit/e47b97383d60379ce829f5dcd37b5a79641eb141))
* **programs:** hide unapproved and inactive programs from non-owners in program listings ([d62559e](https://github.com/sarafrika/elimika/commit/d62559e3e9eb81f46099cab1ec8439363f101d62))
* **programs:** list free programs through a dedicated price query instead of a price filter ([f941c35](https://github.com/sarafrika/elimika/commit/f941c355a059fd79fcfbf939022a9747de8f1b6c))
* **programs:** scope program enrolment listings to the caller's standing ([a125e2e](https://github.com/sarafrika/elimika/commit/a125e2e88e9d7b5006c38ca03b4fa8fa157defae))
* **rubric:** apply the rubric read rule to rubric, criteria, scoring-level and matrix reads ([4d68e55](https://github.com/sarafrika/elimika/commit/4d68e550fbaf50e242dbd700c0db306675323ecb))
* **rubric:** limit course-rubric association writes to the course owner and to public or own rubrics ([7605faf](https://github.com/sarafrika/elimika/commit/7605fafb1295a13bccaeb551224be271cdae8b4b))
* **rubric:** reject scoring cells whose scoring level belongs to a different rubric than their criterion ([4ff698d](https://github.com/sarafrika/elimika/commit/4ff698de4dc782cfbb65bd7146745ac73035b216))
* **rubric:** restrict rubric, criteria, scoring-level and matrix writes to the rubric's course creator or a platform admin ([ae21aef](https://github.com/sarafrika/elimika/commit/ae21aefd27b602313f826ae5075b5e7a0588e351))
* **rubrics:** keep private rubrics out of discovery for non-owners and honour type with a search term ([738d2a3](https://github.com/sarafrika/elimika/commit/738d2a31146d1b18932ea839ee234ccc227d3ccd))
* **rubrics:** scope rubric listing and search to public rubrics plus the caller's own ([7675594](https://github.com/sarafrika/elimika/commit/7675594e78c972986ad6024c75a3be99771a6fe7))
* **search:** escape LIKE wildcards in generic, course and rubric search input ([2625af9](https://github.com/sarafrika/elimika/commit/2625af93722c1c0e48f598c20aa9168e27f8f143))
* **search:** match per-index read flags ignoring separators so env vars enable marketplace_jobs ([6ecdac1](https://github.com/sarafrika/elimika/commit/6ecdac1c9bd6185c01f051a9be7b4a979897e216))
* **search:** re-check people hits in global search against SQL memberships and restate totals ([8294b87](https://github.com/sarafrika/elimika/commit/8294b8757ee2693bee2c45d3351a3235eefd943a))
* **search:** restate totals when hydration drops hits via a shared SearchResults helper ([3eb48ca](https://github.com/sarafrika/elimika/commit/3eb48ca937690c994e923bb5ba8cd43607b6b973))
* **shared:** register search index collection with every read-write transaction so commit-time flushes are captured ([2239ff1](https://github.com/sarafrika/elimika/commit/2239ff1fb7d8c62c49626eeed82567a0d56fcf26))
* **shared:** restrict paged listing sorts to per-endpoint allow-lists ([a4bfa99](https://github.com/sarafrika/elimika/commit/a4bfa996cb75c214afb4dc32ce57d4476e5d4087))
* **student:** include learners enrolled on a course creator's own courses and programs in the directory scope ([ed1ab99](https://github.com/sarafrika/elimika/commit/ed1ab99529172af8ed7b38a5c6f81a16e3a5b4cc))
* **student:** scope student directory list and search to learners related to the caller ([d85f00e](https://github.com/sarafrika/elimika/commit/d85f00ecc6cd28dfd16ee7c0fd754ff3df8bd171))
* **student:** serve explicit uuid lookups of up to 100 students unscoped but projected to display identity ([ef828cc](https://github.com/sarafrika/elimika/commit/ef828cc6ea8aa8334858d6dfb713c96cee582ff6))
* **tenancy:** guard organisation and branch search against a null filter specification ([ed091fb](https://github.com/sarafrika/elimika/commit/ed091fbcdf022bef68b6c980ee59b7165ea2a3a8))
* **tenancy:** look up users by email case-insensitively with a lower(email) index ([068d35a](https://github.com/sarafrika/elimika/commit/068d35a53f9ab83cffc4bfcc5b9770538e6ce35b))
* **tenancy:** match user full names without a middle name in full_name search ([4ceca10](https://github.com/sarafrika/elimika/commit/4ceca10debc435a7f4d1b6b77dc82aa6e40a5c56))
* **tenancy:** validate sort against the filterable allow-list on organisation, branch and org-user lists ([8a8058b](https://github.com/sarafrika/elimika/commit/8a8058b71c98fb077764694df3cf2421d019111b))
* **tracking:** redact search, location and email query parameters before persisting request audit rows ([9b21c0a](https://github.com/sarafrika/elimika/commit/9b21c0af35001f43eda47d11c963086541d99c03))


### Features

* **classes:** index class definitions and marketplace jobs in the classes and marketplace_jobs search indexes ([c992ea1](https://github.com/sarafrika/elimika/commit/c992ea133b2715c409f64ee469c85ed57112cb1f))
* **classes:** re-index an instructor's classes when their user account is renamed ([9b275ff](https://github.com/sarafrika/elimika/commit/9b275ff5eec887e68f618eedd26074041c51c892))
* **classes:** route q searches on class and marketplace job listings to the search index with a database title fallback ([bcc7b59](https://github.com/sarafrika/elimika/commit/bcc7b59c153324055b570698fb4acb71192dddba))
* **course:** add batch course and program approval lookups to the course info SPI ([8dff2f6](https://github.com/sarafrika/elimika/commit/8dff2f695d907ba2ab99f248fb438345afc8fc28))
* **course:** index courses, programs and rubrics in search with caller scopes mirroring the SQL visibility rules ([1c99cf1](https://github.com/sarafrika/elimika/commit/1c99cf19cf76de0a8eb8b043ae35a5f535b0f0d6))
* **course:** route q on course, program and rubric listings to search with SQL fallback ([7d78bcc](https://github.com/sarafrika/elimika/commit/7d78bccdaa27abb1517ecacb5dc2cafa263a6d4f))
* **enrollment:** expose the students an instructor teaches through the enrollment lookup SPI ([6004205](https://github.com/sarafrika/elimika/commit/60042052ab1354864568b9fae1634b1c0a5ea30f))
* **instructor:** add instructors search index source with skill, experience and review triggers ([f5ed210](https://github.com/sarafrika/elimika/commit/f5ed210473dd7a8423af01a4d13b0e06b7cfa7a7))
* **instructor:** route q on instructor list and search endpoints through the instructors index ([636a460](https://github.com/sarafrika/elimika/commit/636a4604e508d9fc7e59901bfac77d958342a99a))
* **search:** add durable indexing listener, blue/green rebuilds, reconciliation and admin endpoints ([17db179](https://github.com/sarafrika/elimika/commit/17db179e6f955305cd9a6962dce7a9d08ef1f558))
* **search:** add global search providers for all eight indexes in their owning modules ([9b7d960](https://github.com/sarafrika/elimika/commit/9b7d960fead1f72c4c4bfbfd400e4b81b0a891cc))
* **search:** add search module with Meilisearch gateway, index state table and search config ([a31fefb](https://github.com/sarafrika/elimika/commit/a31fefb4169bb100d6c916a2785acab8858398ca))
* **search:** add the global search provider contract and a per-index multi-search to the gateway ([d0ca633](https://github.com/sarafrika/elimika/commit/d0ca633f82a9c404ae5f36448ff8a4add54f458e))
* **search:** rebuild every index nightly on search.full-rebuild-cron, skipping indexes already rebuilding ([797b2f1](https://github.com/sarafrika/elimika/commit/797b2f17dc981bec8e414612c95a7ddce14342eb))
* **search:** serve global search at GET /api/v1/search and /api/v1/search/{type} with anonymous access ([7db341f](https://github.com/sarafrika/elimika/commit/7db341f6e9e10c2af9b0a56a195db37e5f41737c))
* **shared:** add engine-neutral search contracts and transaction-bound indexing requests ([a97c926](https://github.com/sarafrika/elimika/commit/a97c9268e0780f32eb53b11c72114ccf7ffde3a4))
* **tenancy:** add people and organisations search index sources with entity triggers ([336c8ea](https://github.com/sarafrika/elimika/commit/336c8ea41906083f397ba3344f41502aeb9f3402))
* **tenancy:** route q on user, org roster, admin-eligible and organisation searches to scoped people and organisations indexes with SQL fallback ([b65925f](https://github.com/sarafrika/elimika/commit/b65925fabb399220d015a664cd60e1f91147bd64))


### Performance Improvements

* **course:** batch category name lookups for course list and search pages ([5287a7e](https://github.com/sarafrika/elimika/commit/5287a7edc6f9f975551afd8905b851027eb19267))

# [2.152.0](https://github.com/sarafrika/elimika/compare/v2.151.0...v2.152.0) (2026-09-17)


### Features

* **marketplace:** check an instructor's eligibility for many jobs in one call ([66f5a60](https://github.com/sarafrika/elimika/commit/66f5a60a4e3e7d6315f16c16c127747147f9a677))
* **marketplace:** record each job application's activity and let its parties read it ([f984abe](https://github.com/sarafrika/elimika/commit/f984abe344f78d02cf6436b80ee321f776f96044))
* **marketplace:** show the branch contact to a job's hired instructor, its organisation and admins ([a99f5ce](https://github.com/sarafrika/elimika/commit/a99f5ce498a1f827e93070a2069cadd5de6d3a67))
* **marketplace:** summarise each application's job on instructor application reads ([d5fb35c](https://github.com/sarafrika/elimika/commit/d5fb35c37539f8fb2f6a0b20dfc757907a5b9578))

# [2.151.0](https://github.com/sarafrika/elimika/compare/v2.150.2...v2.151.0) (2026-09-17)


### Bug Fixes

* **booking:** price bookings from the instructor's approved rate card ([64a12c5](https://github.com/sarafrika/elimika/commit/64a12c5b3f505e49e25a72d25a3ad832b7885f9e))


### Features

* **timetabling:** report distinct students on the instructor roster ([222cee6](https://github.com/sarafrika/elimika/commit/222cee673def647d7795d68c872a6ddc8433c2ab))

## [2.150.2](https://github.com/sarafrika/elimika/compare/v2.150.1...v2.150.2) (2026-09-17)


### Bug Fixes

* **marketplace:** deliver job notifications to the organisation user who posted the job ([c3d812c](https://github.com/sarafrika/elimika/commit/c3d812c2276fd907ee620ff5e5ea46ac17198bae))

## [2.150.1](https://github.com/sarafrika/elimika/compare/v2.150.0...v2.150.1) (2026-09-17)


### Bug Fixes

* **course:** deliver training application decisions to the organisation that applied ([9199e43](https://github.com/sarafrika/elimika/commit/9199e43c2f6c65f546d4ff386039d2447818a9e7))

# [2.150.0](https://github.com/sarafrika/elimika/compare/v2.149.0...v2.150.0) (2026-09-17)


### Bug Fixes

* **classes:** resolve the organisation's approved rate on the class billing basis ([b505c70](https://github.com/sarafrika/elimika/commit/b505c7024299f74cc9b5da79d4ad8bb37fa49455))
* **course:** store an unpriced training method as not offered instead of zero ([aeca2be](https://github.com/sarafrika/elimika/commit/aeca2be717fc88ce8411f2e0fc01a9797aa93d9e))
* **marketplace:** gate applying and hiring on the instructor's approved rate for the job's basis ([8bf2f93](https://github.com/sarafrika/elimika/commit/8bf2f934dbde18bf6ac1c5bc514f49c24f8bbf03))
* **marketplace:** require an approved rate for the job's basis and keep the price above it ([e11adfd](https://github.com/sarafrika/elimika/commit/e11adfd586d77120777e33d8690f9af198370aa8))


### Features

* **classes:** list the students an instructor teaches in an organisation's classes ([3cba1b1](https://github.com/sarafrika/elimika/commit/3cba1b172bafc7db3a56140201d3d4a2e7f828c6))
* **course:** give course creators the full rate card and floor flags on review ([aa85edf](https://github.com/sarafrika/elimika/commit/aa85edf9937737a9d2d1283566204b51bdde4cbf))
* **course:** let approved trainers update their own rates for the course creator to approve ([9477506](https://github.com/sarafrika/elimika/commit/94775065bf73948ab5bd5310220f4f82611c2668))
* **course:** record training application history and when the course creator first opens it ([29d4073](https://github.com/sarafrika/elimika/commit/29d40732b35dfb39220cbfb599e21e2ec4b84843))
* **course:** store offered venues and requirement answers on training applications ([7cb2bb3](https://github.com/sarafrika/elimika/commit/7cb2bb39d5182d9781ae2d8b71c6f64ed79c52a7))

# [2.149.0](https://github.com/sarafrika/elimika/compare/v2.148.0...v2.149.0) (2026-09-17)


### Bug Fixes

* **marketplace:** hold a hired instructor's time as soon as they are hired ([b216f07](https://github.com/sarafrika/elimika/commit/b216f07b22201a5bd9fa01e9c76eef4674023e3b))
* **marketplace:** refuse a hire that clashes with the instructor's schedule ([630c7f9](https://github.com/sarafrika/elimika/commit/630c7f981804bd12daef069091d74bbc9e53a1f2))


### Features

* **notifications:** alert the organisation and instructor when a hire is blocked by a clash ([803a86d](https://github.com/sarafrika/elimika/commit/803a86de1023a20ea9688a66001e78f7de460b08))

# [2.148.0](https://github.com/sarafrika/elimika/compare/v2.147.0...v2.148.0) (2026-09-17)


### Bug Fixes

* **marketplace:** expire open jobs once their first session has started ([883ea87](https://github.com/sarafrika/elimika/commit/883ea87e18463e2f2a75f466764ef5a3e998ed0a))


### Features

* **marketplace:** report each job resource's booking status ([138dd60](https://github.com/sarafrika/elimika/commit/138dd609ab74cc4d6dd5ed6e84591e8583a4cb31))
* **timetabling:** count an instructor's firm job holds as busy time ([a61bfc8](https://github.com/sarafrika/elimika/commit/a61bfc852bd2f4611fcd3df74e92f08864787a62))

# [2.147.0](https://github.com/sarafrika/elimika/compare/v2.146.2...v2.147.0) (2026-09-17)


### Bug Fixes

* **marketplace:** carry the job's branch onto its class and the hired instructor's affiliation ([efa6708](https://github.com/sarafrika/elimika/commit/efa670825fe13b684468ff44eb77599a7c748ce9))
* **tenancy:** keep branch coordinates on partial updates and validate their range ([94f8499](https://github.com/sarafrika/elimika/commit/94f8499db45a95b5edc970fd340ccd8b6d5edbfc))
* **tenancy:** refuse branch routes for a branch outside the path organisation ([df695b5](https://github.com/sarafrika/elimika/commit/df695b5fa040f2acc3c10b256bbda21855986879))


### Features

* **classes:** validate class branches and copy their location pin ([59027ec](https://github.com/sarafrika/elimika/commit/59027ec6364cdcc68303af5953d1f23ad9336c4f))
* **marketplace:** expose applicant count, hired instructor and resource names on jobs ([c095875](https://github.com/sarafrika/elimika/commit/c09587550822d9d83f38f7202e7e7bc6eb6b7b30))
* **marketplace:** filter organisation jobs by branch ([c19b47a](https://github.com/sarafrika/elimika/commit/c19b47a7b3ebe7ffa5b998ae9fba941f284a0300))
* **marketplace:** keep job resources inside the job's branch ([f8cb2f2](https://github.com/sarafrika/elimika/commit/f8cb2f2e4431901d4a055c0612ccde65b37fa595))
* **marketplace:** require a branch on class jobs and copy its location pin at save ([67fe8f4](https://github.com/sarafrika/elimika/commit/67fe8f46d9b90b32d585d543ee97486a4503ed13))
* **resourcing:** require every organisation resource to belong to one of its branches ([becb550](https://github.com/sarafrika/elimika/commit/becb550b05437c378897d226b0a59bbb0d089599))
* **tenancy:** expose training branch location lookups through the tenancy spi ([ba56e6b](https://github.com/sarafrika/elimika/commit/ba56e6b719472257269a1e477fbbebdc601ec165))

## [2.146.2](https://github.com/sarafrika/elimika/compare/v2.146.1...v2.146.2) (2026-09-10)


### Bug Fixes

* **marketplace:** make hiring the last decision and the moment an instructor joins the organisation ([adab7fb](https://github.com/sarafrika/elimika/commit/adab7fb97801c0b5941b0e90c7504a60b6d1df00))

## [2.146.1](https://github.com/sarafrika/elimika/compare/v2.146.0...v2.146.1) (2026-09-09)


### Bug Fixes

* **availability:** record the timezone an instructor's hours are written in ([bc9b788](https://github.com/sarafrika/elimika/commit/bc9b788cf5a091e76057a5b98b9f1495ec78ec9e))
* **marketplace:** expand a job's recruitment holds in the session template's timezone ([297a1ed](https://github.com/sarafrika/elimika/commit/297a1ed77b904c0bcf24bf3451deac1dac55d66c))
* **scheduling:** expand session recurrence in the template's own timezone ([c07a98e](https://github.com/sarafrika/elimika/commit/c07a98e7d000e44beb765f38db29fda9106eee28))

# [2.146.0](https://github.com/sarafrika/elimika/compare/v2.145.0...v2.146.0) (2026-09-09)


### Features

* **marketplace:** affiliate instructors on every hire path and hold their time from application ([80faa8f](https://github.com/sarafrika/elimika/commit/80faa8fc13c52cc4c60768582c90351fcd005f1a))

# [2.145.0](https://github.com/sarafrika/elimika/compare/v2.144.0...v2.145.0) (2026-09-09)


### Features

* **tenancy:** store organisation validation documents and scope their types ([ab13c77](https://github.com/sarafrika/elimika/commit/ab13c77844f04b5954ac6a2dee64aa4dbf2b7402))

# [2.144.0](https://github.com/sarafrika/elimika/compare/v2.143.1...v2.144.0) (2026-09-08)


### Features

* **courses:** carry requirement type, provider and mandatory flag on the public profile ([b8ad6b1](https://github.com/sarafrika/elimika/commit/b8ad6b155128679b783fcf7a254429571b321b34))

## [2.143.1](https://github.com/sarafrika/elimika/compare/v2.143.0...v2.143.1) (2026-09-08)


### Bug Fixes

* **courses:** serve the course itself on the public content endpoint ([1d62f76](https://github.com/sarafrika/elimika/commit/1d62f76c06a1d4fd916e7e4c34e9bb39017800a0))

# [2.143.0](https://github.com/sarafrika/elimika/compare/v2.142.3...v2.143.0) (2026-09-08)


### Bug Fixes

* **catalogue:** carry the course on catalogue rows so a listing needs no per-row fetch ([7cdc259](https://github.com/sarafrika/elimika/commit/7cdc25980b99c9e5fda83e8b6d51d753d314d643))
* **courses:** publish a course's drafted lessons so its curriculum is visible ([a3b0b9d](https://github.com/sarafrika/elimika/commit/a3b0b9de66adc695b6ba0182d62f4cc6cf7dada1))
* **storage:** keep media a course version still points at out of the orphan sweep ([f3d7b00](https://github.com/sarafrika/elimika/commit/f3d7b0012fd495101ce3abbb957df903bbabf7c3))


### Features

* **courses:** embed referenced rubrics by value in course version snapshots ([c423360](https://github.com/sarafrika/elimika/commit/c423360c9878d5850cd17007cefaf40315d2ffff))
* **courses:** pin each enrolment to the course version it was sold against ([c283226](https://github.com/sarafrika/elimika/commit/c283226fe2ce87af76f1079a07ff24aa8b4a37f5))
* **courses:** record every content column in a course version snapshot ([8066bd9](https://github.com/sarafrika/elimika/commit/8066bd998056510751a32776ce220de004029f1f))
* **courses:** restore an approved course version into the draft for review ([b6163fb](https://github.com/sarafrika/elimika/commit/b6163fb1f4c89dbee2d2a9ed65997cec160e72a4))

## [2.142.3](https://github.com/sarafrika/elimika/compare/v2.142.2...v2.142.3) (2026-09-08)


### Bug Fixes

* **course:** cap the course record's footing to the caller's acting dashboard ([c95df99](https://github.com/sarafrika/elimika/commit/c95df9968afd1d81b264d5276ff9f6c3d7939785))

## [2.142.2](https://github.com/sarafrika/elimika/compare/v2.142.1...v2.142.2) (2026-09-07)


### Bug Fixes

* **classes:** stop class listings disclosing instructor pay through sorting and organisation payables ([b3e5f0f](https://github.com/sarafrika/elimika/commit/b3e5f0f0ee8bdda5bd9406e8e8224a3d66576c78))

## [2.142.1](https://github.com/sarafrika/elimika/compare/v2.142.0...v2.142.1) (2026-09-07)


### Bug Fixes

* **courses:** let the stats response advertise its ApiResponse envelope ([e8d6a88](https://github.com/sarafrika/elimika/commit/e8d6a883cdd01e9980a1e5dda0106ec13cbc8a9c))

# [2.142.0](https://github.com/sarafrika/elimika/compare/v2.141.2...v2.142.0) (2026-09-07)


### Bug Fixes

* **courses:** collapse the duplicate approved-application count into one declaration ([e0fd751](https://github.com/sarafrika/elimika/commit/e0fd751495bf3b3cd0af1590eb65a0a4afdb100e))


### Features

* **classes:** require and enforce the class registration window ([0345921](https://github.com/sarafrika/elimika/commit/03459217088c354b495964929ec815d37159f8b5))
* **courses:** expose course statistics scoped to the caller ([0acbce3](https://github.com/sarafrika/elimika/commit/0acbce352f361ad59763afda745f6015314600ff))
* **courses:** list approved trainers with rate cards restricted to the course owner ([4bfc5df](https://github.com/sarafrika/elimika/commit/4bfc5df6d5c4cdcd5d5a8c856d6b58b28937aeeb))
* **courses:** serve course content scoped to the caller ([d9a420c](https://github.com/sarafrika/elimika/commit/d9a420c7fbfc82f27f63060017e9a98c18d1cb9a))

## [2.141.2](https://github.com/sarafrika/elimika/compare/v2.141.1...v2.141.2) (2026-09-05)


### Bug Fixes

* **security:** let the dev profile decide whether the OpenAPI spec is public ([d6c3b3c](https://github.com/sarafrika/elimika/commit/d6c3b3c92a47f01d803d3de1026f46d84c433f6a))

## [2.141.1](https://github.com/sarafrika/elimika/compare/v2.141.0...v2.141.1) (2026-09-05)


### Bug Fixes

* **deps:** bump js-yaml override to 4.3.1 to close two high-severity advisories ([587efce](https://github.com/sarafrika/elimika/commit/587efce1b47692b659453efddeeedbafbcb8be45))

# [2.141.0](https://github.com/sarafrika/elimika/compare/v2.140.0...v2.141.0) (2026-09-05)


### Bug Fixes

* **assessments:** scope quiz and assignment access to the owning course and bind nested records to it ([008fed8](https://github.com/sarafrika/elimika/commit/008fed8560034ffb8abd2784623b8786cf9158f9))
* **booking:** scope admin access to the booking parties and guard create and payment callback ([b01102c](https://github.com/sarafrika/elimika/commit/b01102c592a36e4fe7e95236b1dfd4d61ab754a4))
* **catalogue:** enforce visibility in the query and restrict writes ([48ff770](https://github.com/sarafrika/elimika/commit/48ff7700179c2aa8cd06a673c3ab45f8d9b843c6))
* **certificates:** authorise certificate routes by relationship and make verification public ([772ca43](https://github.com/sarafrika/elimika/commit/772ca430de6956a5e7252e2a36031c23282384c9))
* **commerce:** restrict cart and order access to the buyer, admins and the gateway ([ddaf93b](https://github.com/sarafrika/elimika/commit/ddaf93bf4c6516128f3f5f76e61ecb8c36899194))
* **course-creator:** guard profile routes and scope document reads to the viewer ([838b804](https://github.com/sarafrika/elimika/commit/838b8048acaf2318c3cbb1bcd673f755b5acf4bd))
* **courses:** withhold rate cards, learner rosters and org content from non-parties ([f1cc95c](https://github.com/sarafrika/elimika/commit/f1cc95c1e0517f09c955d29cb87f60d88b3e781e))
* **files:** restrict media reconcile and sweep to platform admins ([7c549df](https://github.com/sarafrika/elimika/commit/7c549df3eb334fe07a61f2f2a57978d672b4ccbf))
* **instructor:** scope credential and directory reads to related parties and pin profile ownership ([a4eb6cf](https://github.com/sarafrika/elimika/commit/a4eb6cf855fba30a21d41e6c233ce606062f845f))
* **marketplace:** scope job application reads and gate advert pay on verified instructors ([1488440](https://github.com/sarafrika/elimika/commit/1488440113866e83b3febf4bab7eff0357e3d2e2))
* **pricing:** limit approved rate card reads to each card's own party and stop echoing rate figures ([8e0a6cf](https://github.com/sarafrika/elimika/commit/8e0a6cf06afee1c608f8add0ac8a9a51d88daf73))
* **programs:** scope training application access to its parties and restrict program writes to the creator ([7e0df47](https://github.com/sarafrika/elimika/commit/7e0df4709164da4ddf96ac7db2e691cdb7948bb4))
* **scheduling:** gate class and availability endpoints on the caller's relation to them ([b110dc6](https://github.com/sarafrika/elimika/commit/b110dc6d62ecdc36052618513224b593be1b9c49))
* **security:** restrict every OpenAPI spec alias to platform admins and authenticate actuator internals ([028d4a8](https://github.com/sarafrika/elimika/commit/028d4a8f5f4d90cac3494164a80b7a3f01c7374a))
* **security:** scope class writes, enrolment rosters and organisation figures to their owning parties ([63d9f9a](https://github.com/sarafrika/elimika/commit/63d9f9a2f9b85bdd505f4d9db0c0198242b29cb6))
* **security:** scope contact details on user and organisation roster routes ([e935f57](https://github.com/sarafrika/elimika/commit/e935f5737577af98690ac3214d1b4bde714f2e95))
* **security:** scope enrolment, roster, eligibility and obligation access to the party they belong to ([3a8567b](https://github.com/sarafrika/elimika/commit/3a8567b5eeb40af82ccbfb68655bfdc83a32f9d3))
* **students:** restrict guardian contacts, student writes and guardian links to the learner's own party ([b586e75](https://github.com/sarafrika/elimika/commit/b586e7551f2b49a69fb67db63571f9db4d25d4d9))


### Features

* **search:** allow-list filterable and sortable entity fields ([e537b59](https://github.com/sarafrika/elimika/commit/e537b59ca8c67c4874b96e4b7b13cab1ddc5c11d))


### Performance Improvements

* **security:** resolve caller identity and organisation membership once per request ([ac10b88](https://github.com/sarafrika/elimika/commit/ac10b88fc349d170bc0ed32c32dc9ebdfec08f76))

# [2.140.0](https://github.com/sarafrika/elimika/compare/v2.139.0...v2.140.0) (2026-09-02)


### Features

* affiliate students with class organisation and branch on enrolment ([1717610](https://github.com/sarafrika/elimika/commit/17176108f909f6e9f4e5cf0b9d80e214fae68a95))

# [2.139.0](https://github.com/sarafrika/elimika/compare/v2.138.2...v2.139.0) (2026-09-02)


### Features

* add training branch to class definitions ([8afae7f](https://github.com/sarafrika/elimika/commit/8afae7fee586a37585e9d5573d95e57b62f8a58e))

## [2.138.2](https://github.com/sarafrika/elimika/compare/v2.138.1...v2.138.2) (2026-09-02)


### Bug Fixes

* allow organisation announcement notification type and broadcast domain ([acf4a5c](https://github.com/sarafrika/elimika/commit/acf4a5c541d314cc759a204c02a369cbbd223911))

## [2.138.1](https://github.com/sarafrika/elimika/compare/v2.138.0...v2.138.1) (2026-09-02)


### Bug Fixes

* resolve notification audiences by organisation membership domain ([5c9498d](https://github.com/sarafrika/elimika/commit/5c9498d04811ce52e467c342346761335049839d))

# [2.138.0](https://github.com/sarafrika/elimika/compare/v2.137.2...v2.138.0) (2026-09-02)


### Features

* add organisation outgoing notifications with dispatch record and send endpoint ([299cd89](https://github.com/sarafrika/elimika/commit/299cd895191ed4daa1cf0a68ba147f7b93ff1378))

## [2.137.2](https://github.com/sarafrika/elimika/compare/v2.137.1...v2.137.2) (2026-09-02)


### Bug Fixes

* collapse activity feed enrolments to one per student and class ([9b92813](https://github.com/sarafrika/elimika/commit/9b92813268ae73c0d509a73a404e6023e987f8cd))

## [2.137.1](https://github.com/sarafrika/elimika/compare/v2.137.0...v2.137.1) (2026-09-02)


### Bug Fixes

* harden organisation activity feed limit and row mapping ([8365a61](https://github.com/sarafrika/elimika/commit/8365a618a663cf4372c24c07e72fdae2703405ed))

# [2.137.0](https://github.com/sarafrika/elimika/compare/v2.136.0...v2.137.0) (2026-09-02)


### Features

* add organisation activity feed endpoint ([079735e](https://github.com/sarafrika/elimika/commit/079735ee333d3f654adce9a8accc83914a69377a))

# [2.136.0](https://github.com/sarafrika/elimika/compare/v2.135.0...v2.136.0) (2026-09-02)


### Features

* add organisation monthly settled payouts endpoint ([a1fc6c5](https://github.com/sarafrika/elimika/commit/a1fc6c58ae0c2a1e71ea6cd88ae91125ff8645cc))

# [2.135.0](https://github.com/sarafrika/elimika/compare/v2.134.8...v2.135.0) (2026-09-02)


### Bug Fixes

* allow starting a class with attended or absent enrolments ([9757c8a](https://github.com/sarafrika/elimika/commit/9757c8ad9fa3d5bac762f1adb8b71fd8ca17706a))


### Features

* add weekly growth endpoint and count enrolment trends by unique student-course ([85fc271](https://github.com/sarafrika/elimika/commit/85fc271d6f771fd3e978728d32ff039758936059))

## [2.134.8](https://github.com/sarafrika/elimika/compare/v2.134.7...v2.134.8) (2026-09-01)


### Bug Fixes

* persist class session timezones ([9b96da2](https://github.com/sarafrika/elimika/commit/9b96da24b7f677416ba17d1b28673e4500117897))

## [2.134.7](https://github.com/sarafrika/elimika/compare/v2.134.6...v2.134.7) (2026-08-31)


### Bug Fixes

* derive class duration from scheduled start and end times ([705d32e](https://github.com/sarafrika/elimika/commit/705d32ee1311ffb43f0548983aa60fbca5247cfa))

## [2.134.6](https://github.com/sarafrika/elimika/compare/v2.134.5...v2.134.6) (2026-08-31)


### Bug Fixes

* attribute organisation work on instructor schedule ([3560ed4](https://github.com/sarafrika/elimika/commit/3560ed41bb95ca3ae971a857cef4eb5b5b266ed9))

## [2.134.5](https://github.com/sarafrika/elimika/compare/v2.134.4...v2.134.5) (2026-08-29)


### Bug Fixes

* derive class schedule end times ([81cf035](https://github.com/sarafrika/elimika/commit/81cf035d3e938079dbee02ac8f6056dc8ceb01d5))

## [2.134.4](https://github.com/sarafrika/elimika/compare/v2.134.3...v2.134.4) (2026-08-28)


### Bug Fixes

* notify workflow state changes ([58c0fd2](https://github.com/sarafrika/elimika/commit/58c0fd2be8c403252ce6c5f503516f25e158a157))

## [2.134.3](https://github.com/sarafrika/elimika/compare/v2.134.2...v2.134.3) (2026-08-28)


### Bug Fixes

* **commerce:** recover repeated completed cart checkout ([350bd2c](https://github.com/sarafrika/elimika/commit/350bd2c67bbd47dda945c4dab61db8fa7c3a2fa7))

## [2.134.2](https://github.com/sarafrika/elimika/compare/v2.134.1...v2.134.2) (2026-08-26)


### Bug Fixes

* exclude mail from backend health checks ([6d3e1b6](https://github.com/sarafrika/elimika/commit/6d3e1b6c784bd284180f85fa31dfb8bf5983d858))

## [2.134.1](https://github.com/sarafrika/elimika/compare/v2.134.0...v2.134.1) (2026-08-26)


### Bug Fixes

* harden journey enrollment and notifications ([c92f63a](https://github.com/sarafrika/elimika/commit/c92f63a443bbfc13d1b40f9ee3b9aeca9e26babc))

# [2.134.0](https://github.com/sarafrika/elimika/compare/v2.133.1...v2.134.0) (2026-08-24)


### Bug Fixes

* **enrolment:** stop a checkout seat hold from reading back as an enrolment ([27aed17](https://github.com/sarafrika/elimika/commit/27aed173e717ded223551718756b55b8c5aa4e05))


### Features

* **commerce:** tell the client whether checkout collects a payment ([6f6ec8b](https://github.com/sarafrika/elimika/commit/6f6ec8b6309ebd0281f14083b7bce170e3d680cd))

## [2.133.1](https://github.com/sarafrika/elimika/compare/v2.133.0...v2.133.1) (2026-08-20)


### Bug Fixes

* return all instructor documents by instructor ([f34ca78](https://github.com/sarafrika/elimika/commit/f34ca787c340527f3fcac54e18c2053db67004b4))

# [2.133.0](https://github.com/sarafrika/elimika/compare/v2.132.3...v2.133.0) (2026-08-18)


### Features

* **notifications:** tell organisations when their training application is decided ([493dc02](https://github.com/sarafrika/elimika/commit/493dc02b45b85a38968563e4f4f451127e25e008))

## [2.132.3](https://github.com/sarafrika/elimika/compare/v2.132.2...v2.132.3) (2026-08-18)


### Bug Fixes

* **marketplace:** point recruitment notifications at routes that exist ([8ab4aad](https://github.com/sarafrika/elimika/commit/8ab4aadbfdccb056bdce3c1417591c9608c69a00))

## [2.132.2](https://github.com/sarafrika/elimika/compare/v2.132.1...v2.132.2) (2026-08-18)


### Bug Fixes

* **courses:** unblock organisation training applications on partial rate cards ([909747c](https://github.com/sarafrika/elimika/commit/909747cd30311104941a5768921bf2ae220c7a37))

## [2.132.1](https://github.com/sarafrika/elimika/compare/v2.132.0...v2.132.1) (2026-08-18)


### Bug Fixes

* align education years and profile document uploads ([80f10af](https://github.com/sarafrika/elimika/commit/80f10afd730f55a24cfb2f8bb553050a89291513))

# [2.132.0](https://github.com/sarafrika/elimika/compare/v2.131.0...v2.132.0) (2026-08-17)


### Features

* **marketplace:** notify applicants at every recruitment stage and let them withdraw ([c1825dc](https://github.com/sarafrika/elimika/commit/c1825dc6353b34fe591bbae3611beb7834cafe06))

# [2.131.0](https://github.com/sarafrika/elimika/compare/v2.130.1...v2.131.0) (2026-08-17)


### Bug Fixes

* **persistence:** default NOT NULL columns in Java so inserts stop failing ([ec5bda1](https://github.com/sarafrika/elimika/commit/ec5bda1ac06f58052485f39d3826590984df484b))


### Features

* bootstrap platform admin from keycloak ([8c1b0d5](https://github.com/sarafrika/elimika/commit/8c1b0d5352f3f4929fce284accf042f7edc21e2d))

## [2.130.1](https://github.com/sarafrika/elimika/compare/v2.130.0...v2.130.1) (2026-08-08)


### Bug Fixes

* **marketplace:** resolve approved rates in the job's contracted basis ([d28a10b](https://github.com/sarafrika/elimika/commit/d28a10b6a3abf5c75b82d4090cc1c258592eb3b3))

# [2.130.0](https://github.com/sarafrika/elimika/compare/v2.129.0...v2.130.0) (2026-08-08)


### Features

* **classes:** expose the contracted rate basis on jobs and class definitions ([525135f](https://github.com/sarafrika/elimika/commit/525135f5fdd9a78a7e00afd5eb289fc43c2b0c07))

# [2.129.0](https://github.com/sarafrika/elimika/compare/v2.128.1...v2.129.0) (2026-08-08)


### Features

* **pricing:** price instructor rate cards per hour, per session and per day ([7c6bb84](https://github.com/sarafrika/elimika/commit/7c6bb84ff4bb3a41d6304115a3b7454e6a822961))

## [2.128.1](https://github.com/sarafrika/elimika/compare/v2.128.0...v2.128.1) (2026-08-08)


### Bug Fixes

* **commerce:** record captured orders and write the payment rows reports read ([8e858f7](https://github.com/sarafrika/elimika/commit/8e858f7dff4100fd6e70cbc480ea48cc06d24131))

# [2.128.0](https://github.com/sarafrika/elimika/compare/v2.127.0...v2.128.0) (2026-08-08)


### Features

* **commerce:** hold the seat at checkout and settle payments without the browser ([9a20598](https://github.com/sarafrika/elimika/commit/9a20598f3cbf7203fed1524037c7313f58be37b8))

# [2.127.0](https://github.com/sarafrika/elimika/compare/v2.126.1...v2.127.0) (2026-08-08)


### Features

* **pricing:** bill classes per hour, per session or per day on one contracted basis ([9723a80](https://github.com/sarafrika/elimika/commit/9723a8081d44820fd8d5ab56fad8c67c33ba9461))

## [2.126.1](https://github.com/sarafrika/elimika/compare/v2.126.0...v2.126.1) (2026-08-08)


### Bug Fixes

* **classes:** withhold instructor pay from anyone outside the agreement ([648595c](https://github.com/sarafrika/elimika/commit/648595cc1d0cdd076e2c72dc5dae5f5a6a9aee47))

# [2.126.0](https://github.com/sarafrika/elimika/compare/v2.125.0...v2.126.0) (2026-08-08)


### Features

* **enrolment:** refuse checkout when our records say the learner cannot join ([3eaa6ff](https://github.com/sarafrika/elimika/commit/3eaa6fff3e5f59dbb3afeeed443f386dbbf5ceea))

# [2.125.0](https://github.com/sarafrika/elimika/compare/v2.124.0...v2.125.0) (2026-08-08)


### Features

* **commerce:** enrol the student once their class payment is captured ([6c139d4](https://github.com/sarafrika/elimika/commit/6c139d4edb59e28f7bb447ecf5537aba8ce580f7))

# [2.124.0](https://github.com/sarafrika/elimika/compare/v2.123.0...v2.124.0) (2026-08-07)


### Features

* **profiles:** store the searched place name alongside its coordinates ([98336c3](https://github.com/sarafrika/elimika/commit/98336c309f16ba37f7e9bcec08a5b2974ba092f4))

# [2.123.0](https://github.com/sarafrika/elimika/compare/v2.122.0...v2.123.0) (2026-08-07)


### Features

* **classes:** create the class as a separate step from assigning the job's instructor ([5c98e81](https://github.com/sarafrika/elimika/commit/5c98e8152d4c00a2d84ffafe90cc57976cdda644))

# [2.122.0](https://github.com/sarafrika/elimika/compare/v2.121.2...v2.122.0) (2026-08-07)


### Features

* **classes:** separate what a class sells for from what its instructor is paid ([2cfcff5](https://github.com/sarafrika/elimika/commit/2cfcff59e2cf4e36712a2c947aea798875658923))

## [2.121.2](https://github.com/sarafrika/elimika/compare/v2.121.1...v2.121.2) (2026-08-07)


### Bug Fixes

* **classes:** flush job resource and session template deletes before re-inserting them on update ([480f1b8](https://github.com/sarafrika/elimika/commit/480f1b8f28d82dfe7f7dc4ce5ddbe11b26be98ec))

## [2.121.1](https://github.com/sarafrika/elimika/compare/v2.121.0...v2.121.1) (2026-08-04)


### Bug Fixes

* **deploy:** stop compose file detection aborting the deploy under pipefail ([ea1f7a6](https://github.com/sarafrika/elimika/commit/ea1f7a6a6e5e720c243ef667808b162cbf437154))

# [2.121.0](https://github.com/sarafrika/elimika/compare/v2.120.1...v2.121.0) (2026-08-04)


### Features

* **wallet:** add a double-entry ledger dual-written alongside wallet balances ([052b697](https://github.com/sarafrika/elimika/commit/052b697e8f99ecb43f4ce47b636b3c5b842915f7))

## [2.120.1](https://github.com/sarafrika/elimika/compare/v2.120.0...v2.120.1) (2026-08-04)


### Bug Fixes

* **commerce:** charge the platform fee before splitting revenue and record what the platform retains ([97791a6](https://github.com/sarafrika/elimika/commit/97791a6578c0dbdaad8243f74d67370ec4970d25))

# [2.120.0](https://github.com/sarafrika/elimika/compare/v2.119.1...v2.120.0) (2026-08-03)


### Features

* **payout:** record what an organisation owes an instructor as a settleable obligation ([51bfdc3](https://github.com/sarafrika/elimika/commit/51bfdc3335dab0bba3b3612aac192aecb8438c65))

## [2.119.1](https://github.com/sarafrika/elimika/compare/v2.119.0...v2.119.1) (2026-08-03)


### Bug Fixes

* **tenancy:** restrict the user search to platform administrators ([aed847d](https://github.com/sarafrika/elimika/commit/aed847db0237e09b97dea73faa4a0868bb9671cf))

# [2.119.0](https://github.com/sarafrika/elimika/compare/v2.118.1...v2.119.0) (2026-08-01)


### Features

* **tenancy:** add a batch user directory endpoint that carries no contact details ([50bd642](https://github.com/sarafrika/elimika/commit/50bd6426ba80a2d0ed3be1110cda9ba72624466d))

## [2.118.1](https://github.com/sarafrika/elimika/compare/v2.118.0...v2.118.1) (2026-08-01)


### Bug Fixes

* **revenue:** report only earnings that are actually credited and make wallet credits durable ([cfbbd8d](https://github.com/sarafrika/elimika/commit/cfbbd8d9a6af1e2e4efb4fce8e94ba706bad7ae1))

# [2.118.0](https://github.com/sarafrika/elimika/compare/v2.117.0...v2.118.0) (2026-08-01)


### Features

* **tenancy:** add a self-scoped users/me endpoint for the sign-in bootstrap ([25b18da](https://github.com/sarafrika/elimika/commit/25b18da6f3fcbd408f72caa3e39dd950cde1099b))

# [2.117.0](https://github.com/sarafrika/elimika/compare/v2.116.0...v2.117.0) (2026-08-01)


### Bug Fixes

* **course:** scope quiz attempt and assignment submission listings to the calling learner ([116b19c](https://github.com/sarafrika/elimika/commit/116b19c7350671be4006523ec6d5a6b55de5624e))
* **security:** scope skills-fund, competition, user, system-rule and wallet endpoints to their owner ([be8ba4b](https://github.com/sarafrika/elimika/commit/be8ba4b6108f0c91bb38bb826796bb7e02b2edde))
* **tenancy:** require organisation membership to read or manage groups, branches and org settings ([f875c52](https://github.com/sarafrika/elimika/commit/f875c5228b6e3408a9cfe4d102cbaa7b09407855))
* **tenancy:** restrict the admin console to platform administrators ([623220f](https://github.com/sarafrika/elimika/commit/623220f7718b580bbb71e9533942e96dc89a4ac1))


### Features

* **course:** add enrolled-learner authorization primitives for course material ([8db0644](https://github.com/sarafrika/elimika/commit/8db06445a9d080d2e83096f663ed1deadfec8552))
* **course:** derive the learner's course enrolment server-side for quiz and assignment flows ([ca89a50](https://github.com/sarafrika/elimika/commit/ca89a50f9f26df94c469ce1629d68439d6566cf0))
* **course:** let enrolled learners read their own gradebook and the rubrics they are graded against ([5cf6281](https://github.com/sarafrika/elimika/commit/5cf62813c03fbc077a879f3d7ec077ac4e26e33a))
* **course:** open quiz, assignment and lesson reads to enrolled learners with entitlement-scoped search ([08c2f68](https://github.com/sarafrika/elimika/commit/08c2f68c2b6589dd5bbe201fbc989813298ede5e))
* **tenancy:** scope student groups by branch and academic tier with a paged roster ([a712607](https://github.com/sarafrika/elimika/commit/a7126078912387357e034bbed5ee07e8f444e0df))


### Performance Improvements

* **security:** resolve caller identity and domains once per request instead of per authorization check ([0934061](https://github.com/sarafrika/elimika/commit/0934061580e0d94f3fa13459f303649330163fd9))

# [2.116.0](https://github.com/sarafrika/elimika/compare/v2.115.0...v2.116.0) (2026-07-28)


### Features

* **course:** require a real course relationship to manage a gradebook ([1dbde87](https://github.com/sarafrika/elimika/commit/1dbde87b421d746d6bda04adb70ad12e9a270a72))
* **tenancy:** close direct student creation so students only join by accepting an invitation ([7c14e24](https://github.com/sarafrika/elimika/commit/7c14e24f0db86e7d6bd8bd6dea61032a6dc0bdaa))
* **tenancy:** invite existing members and whole student groups without re-forming affiliations ([71dd0c5](https://github.com/sarafrika/elimika/commit/71dd0c51e553a927c79cc29d54b6be527cddee0a))

# [2.115.0](https://github.com/sarafrika/elimika/compare/v2.114.0...v2.115.0) (2026-07-28)


### Features

* **notifications:** email organisation invitations and guardian consent requests ([2a9c909](https://github.com/sarafrika/elimika/commit/2a9c909191fa1f0500eff7cd2db907a08a25cb70))
* **tenancy:** accept invitations with explicit consent and guardian approval for minors ([232b24a](https://github.com/sarafrika/elimika/commit/232b24a22ed094b2f6783df93c4fe252f63f0c22))
* **tenancy:** add organisation invitation offers with manager-scoped send, revoke and resend ([74f3a0b](https://github.com/sarafrika/elimika/commit/74f3a0bf30593cb714e25b663442ccb4f0c8c8ae))
* **tenancy:** add organisation invitation tables and affiliation consent columns ([9a8f8de](https://github.com/sarafrika/elimika/commit/9a8f8dee9a1ed7337158a3f6c8e5c344ccb85b1c))
* **timetabling:** scope student performance reads to the organisation's own classes ([2eb7d78](https://github.com/sarafrika/elimika/commit/2eb7d781a0f37f19e530477ef91881f316f8fab3))

# [2.114.0](https://github.com/sarafrika/elimika/compare/v2.113.0...v2.114.0) (2026-07-28)


### Features

* **classes:** derive class training fee from the creator-approved rate card ([a7e33f5](https://github.com/sarafrika/elimika/commit/a7e33f53637b873964cc55a3fae18f4adbfd98f0))

# [2.113.0](https://github.com/sarafrika/elimika/compare/v2.112.0...v2.113.0) (2026-07-28)


### Features

* **classes:** persist the category a class falls under for program-backed classes ([c561dec](https://github.com/sarafrika/elimika/commit/c561dec07d01c26138fbf99761585850c8359e1f))

# [2.112.0](https://github.com/sarafrika/elimika/compare/v2.111.0...v2.112.0) (2026-07-28)


### Features

* **classes:** bind marketplace job target groups to organisation student groups ([6d14812](https://github.com/sarafrika/elimika/commit/6d14812a7dc746b733a37794f98ca36a8dd21c4a))

# [2.111.0](https://github.com/sarafrika/elimika/compare/v2.110.0...v2.111.0) (2026-07-28)


### Features

* **tenancy:** expose organisation verification endpoints and record verification requests ([91e7c29](https://github.com/sarafrika/elimika/commit/91e7c2988e5fde630b021051398a7100e43fbf46))

# [2.110.0](https://github.com/sarafrika/elimika/compare/v2.109.0...v2.110.0) (2026-07-28)


### Features

* **classes:** assign the instructor directly when an organisation names one at class creation ([d66531c](https://github.com/sarafrika/elimika/commit/d66531c63c1ae202e535bedd78da37012265bf37))

# [2.109.0](https://github.com/sarafrika/elimika/compare/v2.108.0...v2.109.0) (2026-07-28)


### Features

* **classes:** back marketplace job service type, preferred instructor, target groups and reminder delivery ([291da70](https://github.com/sarafrika/elimika/commit/291da70ac616f733b3c2bdcea8ced07efad0993c))
* **classes:** recruitment funnel stages for marketplace applications ([b5dd740](https://github.com/sarafrika/elimika/commit/b5dd740e50298e8a5829ce9b63a75c50a1160854))

# [2.107.0](https://github.com/sarafrika/elimika/compare/v2.106.0...v2.107.0) (2026-07-27)


### Features

* **classes:** recruitment funnel stages for marketplace applications ([b5dd740](https://github.com/sarafrika/elimika/commit/b5dd740e50298e8a5829ce9b63a75c50a1160854))
* **course:** approval-gated course content for organisations ([59e5029](https://github.com/sarafrika/elimika/commit/59e5029054b0737db69b8c12f72fa30028a54892))
* **course:** restrict lesson-content endpoint to authorized readers ([8a59a97](https://github.com/sarafrika/elimika/commit/8a59a97cad52af970bc20e5570a529a63f0f5ef1))

# [2.108.0](https://github.com/sarafrika/elimika/compare/v2.107.0...v2.108.0) (2026-07-27)


### Features

* **course:** restrict lesson-content endpoint to authorized readers ([ff73344](https://github.com/sarafrika/elimika/commit/ff733447899a363b99275eb6b58d3b92fbe7ac3c))

# [2.107.0](https://github.com/sarafrika/elimika/compare/v2.106.0...v2.107.0) (2026-07-27)


### Features

* **course:** approval-gated course content for organisations ([c558957](https://github.com/sarafrika/elimika/commit/c5589574187e8c8704780e928090b8fcb6db2b67))

# [2.106.0](https://github.com/sarafrika/elimika/compare/v2.105.0...v2.106.0) (2026-07-26)


### Features

* **tenancy:** skills fund domain (sources, transactions, computed KPIs) ([7954f53](https://github.com/sarafrika/elimika/commit/7954f533319b00cc60598b9bf1f54bc053d9dcde))

# [2.105.0](https://github.com/sarafrika/elimika/compare/v2.104.0...v2.105.0) (2026-07-26)


### Features

* **tenancy:** competitions domain (events + team registrations) ([66c3df1](https://github.com/sarafrika/elimika/commit/66c3df1dc45704b7cb6479badf2082080385d363))

# [2.104.0](https://github.com/sarafrika/elimika/compare/v2.103.0...v2.104.0) (2026-07-25)


### Features

* **instructor:** org instructor-summary aggregate endpoint (level/skill/rating/class-count) ([4a108c0](https://github.com/sarafrika/elimika/commit/4a108c06e58a3e729d0d37614552b4cdd59e4b00))
* **tenancy:** student groups domain (cohorts/streams + membership CRUD) ([a5fb7f0](https://github.com/sarafrika/elimika/commit/a5fb7f05936aad82f47c9df454be1cda8d3708ba))

# [2.103.0](https://github.com/sarafrika/elimika/compare/v2.102.0...v2.103.0) (2026-07-24)


### Features

* **tenancy:** add capacity and venue type to training branches ([276917f](https://github.com/sarafrika/elimika/commit/276917fb9e37243ae7780c92e956a9cc5cc85709))
* **timetabling:** add organisation enrolment-trends analytics endpoint ([6a0c090](https://github.com/sarafrika/elimika/commit/6a0c0903ea3161165772182e3215714351db25fd))
* **timetabling:** add organisation today's-growth analytics endpoint ([d8868a1](https://github.com/sarafrika/elimika/commit/d8868a1c09b84282b45d6332b457976ff443657c))
* **timetabling:** add per-class enrolment count and per-student summary endpoints ([002ff03](https://github.com/sarafrika/elimika/commit/002ff0333544631ce18778955404cf0a5cdf4d3f))

# [2.102.0](https://github.com/sarafrika/elimika/compare/v2.101.0...v2.102.0) (2026-07-19)


### Features

* **shared:** serialize timestamps as UTC ISO-8601 with Z and pin JVM to UTC ([51b79be](https://github.com/sarafrika/elimika/commit/51b79bef0cbc6206503611acb9e80013ce35b6ea))

# [2.101.0](https://github.com/sarafrika/elimika/compare/v2.100.0...v2.101.0) (2026-07-17)


### Features

* **course:** let instructors review submitted quiz attempts for grading ([ec36626](https://github.com/sarafrika/elimika/commit/ec366263f63b786a12be3ad147cb09c76d4b178d))

# [2.100.0](https://github.com/sarafrika/elimika/compare/v2.99.0...v2.100.0) (2026-07-17)


### Bug Fixes

* **course:** use null weight for points-sum derived gradebook line items ([45984ee](https://github.com/sarafrika/elimika/commit/45984eec89e928f0f55d2544ef65bd53978d0d91))
* **security:** enforce authorization on assignment, gradebook and rubric APIs ([be65391](https://github.com/sarafrika/elimika/commit/be65391f54f5e44f63bc9df439b3accf6623192d))


### Features

* **course:** add instructor manual grading for quiz text responses ([7613cc0](https://github.com/sarafrika/elimika/commit/7613cc0ef37e5a35d779abf75a1b3ee0578d6164))
* **course:** add student quiz submission and auto-grading ([f4696b2](https://github.com/sarafrika/elimika/commit/f4696b23bfffef502455be47e8771a09bd85fe32))
* **course:** auto-create gradebook line items and defer graded work to rubrics ([7a66d14](https://github.com/sarafrika/elimika/commit/7a66d14095e1c5132577c1e6d8fdf8639b912188))

# [2.99.0](https://github.com/sarafrika/elimika/compare/v2.98.0...v2.99.0) (2026-07-17)


### Bug Fixes

* **security:** restrict course authoring to the owning course creator ([ae3b02d](https://github.com/sarafrika/elimika/commit/ae3b02df79622063aa1c51ceb27e07d14be81e45))
* **tests:** repair class marketplace job tests broken on main ([a0c3966](https://github.com/sarafrika/elimika/commit/a0c3966880788d0f751eeaf269e9cba3268d58d0))


### Features

* **courses:** extend edit review to assessments, requirements and lesson media ([49eb4c3](https://github.com/sarafrika/elimika/commit/49eb4c372806e669bd92eb9377f1e25d1b76b4fc))
* **courses:** review edits to published courses without unpublishing them ([81a3c2c](https://github.com/sarafrika/elimika/commit/81a3c2c208f6a4af12522d3e946b17cf7bf7264e))

# [2.98.0](https://github.com/sarafrika/elimika/compare/v2.97.2...v2.98.0) (2026-07-15)


### Features

* **classes:** add thumbnail upload for organisation class jobs ([8e1dc43](https://github.com/sarafrika/elimika/commit/8e1dc4348e392fd280a93b6a4b3227681cd7381c))

## [2.97.2](https://github.com/sarafrika/elimika/compare/v2.97.1...v2.97.2) (2026-07-14)


### Bug Fixes

* **storage:** delete orphaned document and attachment rows when pruning dead file references ([9084b64](https://github.com/sarafrika/elimika/commit/9084b645cdf69ea0990492433b09b4e319ac86df))

## [2.97.1](https://github.com/sarafrika/elimika/compare/v2.97.0...v2.97.1) (2026-07-14)


### Bug Fixes

* **config:** enable flyway out-of-order migrations to unblock startup ([268f6d4](https://github.com/sarafrika/elimika/commit/268f6d4123fda0763418e7d167bf5ecf34ce2f39))

# [2.97.0](https://github.com/sarafrika/elimika/compare/v2.96.1...v2.97.0) (2026-07-14)


### Features

* **resourcing:** organisation resource booking for class jobs ([dd6d20f](https://github.com/sarafrika/elimika/commit/dd6d20fd35b63df224212797a7ef11823677c427))

## [2.96.1](https://github.com/sarafrika/elimika/compare/v2.96.0...v2.96.1) (2026-07-14)


### Bug Fixes

* **certificates:** repoint student FK to students table, resolve default templates from repository and harden creation validation ([1e9d654](https://github.com/sarafrika/elimika/commit/1e9d6546d46960cf9cefd8a8a2ffcfa9f0d9c0b0))

# [2.96.0](https://github.com/sarafrika/elimika/compare/v2.95.1...v2.96.0) (2026-07-13)


### Features

* **moderation:** persist course and program moderation decisions with audit history, expose moderation-history endpoints and scope pending queues to in-review or published content ([f43ed83](https://github.com/sarafrika/elimika/commit/f43ed834bffeedf9be053fcf1cac36fa88c01340))

## [2.95.1](https://github.com/sarafrika/elimika/compare/v2.95.0...v2.95.1) (2026-07-13)


### Bug Fixes

* **quiz:** allow quiz management for creators and instructors who also hold the student domain ([101d5a5](https://github.com/sarafrika/elimika/commit/101d5a5992d716bc3dd57929c0ffd24d821dd54f))

# [2.95.0](https://github.com/sarafrika/elimika/compare/v2.94.1...v2.95.0) (2026-07-13)


### Bug Fixes

* **timetabling:** denormalize real class title, location and capacity onto scheduled instances ([b4b1a0b](https://github.com/sarafrika/elimika/commit/b4b1a0bdc74a8561f92d896f64f3417f19aba787))


### Features

* **classes:** gate marketplace job applications on verification and training approval, add eligibility endpoint and applicant review enrichment ([e9c9bd3](https://github.com/sarafrika/elimika/commit/e9c9bd394b9a868ce363b1839085c27dba6f2140))

## [2.94.1](https://github.com/sarafrika/elimika/compare/v2.94.0...v2.94.1) (2026-07-12)


### Bug Fixes

* **security:** count org-scoped roles in domain checks; keep platform-admin endpoints global-only ([ec4bf94](https://github.com/sarafrika/elimika/commit/ec4bf94248f0395e70c9a7e1af9825a5038ebca3))

# [2.94.0](https://github.com/sarafrika/elimika/compare/v2.93.0...v2.94.0) (2026-07-12)


### Features

* **organisation:** add set-member-domain endpoint and backfill org managers ([d987d32](https://github.com/sarafrika/elimika/commit/d987d32166fe11eb229bb198ccab43d0ace06f3a))

# [2.93.0](https://github.com/sarafrika/elimika/compare/v2.92.0...v2.93.0) (2026-07-10)


### Features

* **commerce:** default mpesa oauth to existing elimika-backend keycloak client ([687de17](https://github.com/sarafrika/elimika/commit/687de174ff78fb3c2473411a00a279462a763337))

# [2.92.0](https://github.com/sarafrika/elimika/compare/v2.91.0...v2.92.0) (2026-07-10)


### Features

* **commerce:** authenticate to mpesa gateway with keycloak client credentials ([4966fc1](https://github.com/sarafrika/elimika/commit/4966fc1af30c4867d7137d387a4f92c4819f2975))

# [2.91.0](https://github.com/sarafrika/elimika/compare/v2.90.1...v2.91.0) (2026-07-10)


### Features

* **course:** add update and withdraw for training applications ([2f6e037](https://github.com/sarafrika/elimika/commit/2f6e0378f8fb22cb460f559e7cb69e1074c2a9a1))

## [2.90.1](https://github.com/sarafrika/elimika/compare/v2.90.0...v2.90.1) (2026-07-10)


### Bug Fixes

* **wallet:** add unique index guarding concurrent duplicate sale credits ([e377791](https://github.com/sarafrika/elimika/commit/e3777915a1d88e3517db87d9f0423ee5b82bbfa3))

# [2.90.0](https://github.com/sarafrika/elimika/compare/v2.89.0...v2.90.0) (2026-07-10)


### Features

* **commerce:** orchestrate m-pesa stk checkout and capture on confirmation ([a246568](https://github.com/sarafrika/elimika/commit/a24656855266a87971ab46d6abad14c4775d7ef1))

# [2.89.0](https://github.com/sarafrika/elimika/compare/v2.88.0...v2.89.0) (2026-07-10)


### Features

* **commerce:** credit instructor and creator wallets on order capture ([8369d90](https://github.com/sarafrika/elimika/commit/8369d90663a8ac82827161ce68bbb571507d7864))

# [2.88.0](https://github.com/sarafrika/elimika/compare/v2.87.0...v2.88.0) (2026-07-09)


### Features

* **classes:** add organisation instructor payables endpoint ([a4517fe](https://github.com/sarafrika/elimika/commit/a4517fe7390728c7bbc1ff14c3194eaa9e1ef3e4))
* **commerce:** capture orders on completion and compute platform fee ([43706aa](https://github.com/sarafrika/elimika/commit/43706aae818e2f7671212071d6e1e3b90dc68066))

# [2.87.0](https://github.com/sarafrika/elimika/compare/v2.86.0...v2.87.0) (2026-07-09)


### Features

* **course:** add past-courses recommendation endpoint ([cd9b309](https://github.com/sarafrika/elimika/commit/cd9b309ef4e1c4c642cd47b72909492c6dcd74fa))

# [2.86.0](https://github.com/sarafrika/elimika/compare/v2.85.0...v2.86.0) (2026-07-09)


### Features

* **notifications:** email and in-app alerts for unsuccessful training applicants ([c1871d8](https://github.com/sarafrika/elimika/commit/c1871d8d9ba0f4c8973b1486eda4498d74345d5e))
* **organisation:** add organisation-scoped dashboard statistics endpoint ([1665749](https://github.com/sarafrika/elimika/commit/1665749c72e769d4d0da7f392c6421d98038f165))

# [2.85.0](https://github.com/sarafrika/elimika/compare/v2.84.0...v2.85.0) (2026-07-09)


### Bug Fixes

* **course:** accept standard audio MIME types for lesson content uploads ([d88d396](https://github.com/sarafrika/elimika/commit/d88d396a7142716b442b1096142bb3489480db68))


### Features

* **availability:** expose instructor availability slot create, update and delete endpoints ([7669791](https://github.com/sarafrika/elimika/commit/76697913b5884b1c7df3d0ec0ca6b28e1666de5d))

# [2.84.0](https://github.com/sarafrika/elimika/compare/v2.83.0...v2.84.0) (2026-07-09)


### Features

* **classes:** add per-session training fee to marketplace class jobs ([940dffc](https://github.com/sarafrika/elimika/commit/940dffc437e2cfcfe026dbb11175e9c098e1993a))

# [2.83.0](https://github.com/sarafrika/elimika/compare/v2.82.0...v2.83.0) (2026-07-09)


### Bug Fixes

* **notifications:** emit inbox timestamps as UTC OffsetDateTime ([2f173be](https://github.com/sarafrika/elimika/commit/2f173bef4fa0a900e5df8300a52864250a0f18dd))


### Features

* **notifications:** scope inbox notifications by recipient domain ([2570141](https://github.com/sarafrika/elimika/commit/2570141f368bc2ea636f49733661f450718ec4cf))

# [2.82.0](https://github.com/sarafrika/elimika/compare/v2.81.0...v2.82.0) (2026-07-08)


### Features

* simplify deployment workflow to run compose pull/up on VPS ([25a59e1](https://github.com/sarafrika/elimika/commit/25a59e1f2ec2f98f16f0ff61130b3a8c3fe0749e))

# [2.81.0](https://github.com/sarafrika/elimika/compare/v2.80.1...v2.81.0) (2026-07-08)


### Features

* migrate deployment pipeline to GitHub-hosted runner with SSH ([bf045ac](https://github.com/sarafrika/elimika/commit/bf045aceaba1e533280cbe734ef55da9a96389bf))

## [2.80.1](https://github.com/sarafrika/elimika/compare/v2.80.0...v2.80.1) (2026-07-08)


### Bug Fixes

* prevent database thread lockups by correcting SMTP properties and making email dispatch asynchronous and non-blocking ([6f2d759](https://github.com/sarafrika/elimika/commit/6f2d7595494420f395202248a1b175e265897907))
* resolve environment validation regex issues in deployment workflow ([e3adedf](https://github.com/sarafrika/elimika/commit/e3adedfbc266e26df10c01b654a2ad6ac508bf28))

# [2.80.0](https://github.com/sarafrika/elimika/compare/v2.79.0...v2.80.0) (2026-06-26)


### Features

* add admin user activity audit endpoints ([f9ed148](https://github.com/sarafrika/elimika/commit/f9ed148a79e8413646e9963d08511609ac657c9c))

# [2.79.0](https://github.com/sarafrika/elimika/compare/v2.78.1...v2.79.0) (2026-06-25)


### Features

* support program-backed class marketplace jobs ([80200d0](https://github.com/sarafrika/elimika/commit/80200d0b27174f36cefdaaf1f8dbdb55af8a127f))

## [2.78.1](https://github.com/sarafrika/elimika/compare/v2.78.0...v2.78.1) (2026-06-25)


### Bug Fixes

* prevent student quiz answer key exposure ([381a4af](https://github.com/sarafrika/elimika/commit/381a4af1e1a11618fa263eab6203dd637a044852))

# [2.78.0](https://github.com/sarafrika/elimika/compare/v2.77.5...v2.78.0) (2026-06-22)


### Features

* add class ratings and reviews ([8ec2398](https://github.com/sarafrika/elimika/commit/8ec23988f29c839bcf84025da772a7671d57658a))

## [2.77.5](https://github.com/sarafrika/elimika/compare/v2.77.4...v2.77.5) (2026-06-22)


### Bug Fixes

* patch dependency and workflow security vulnerabilities ([829ff1c](https://github.com/sarafrika/elimika/commit/829ff1cc9c2c746ffc75fdbc92adce44c652fc59))

## [2.77.4](https://github.com/sarafrika/elimika/compare/v2.77.3...v2.77.4) (2026-06-22)


### Bug Fixes

* support class creation with media uploads ([47236d5](https://github.com/sarafrika/elimika/commit/47236d552a60ce574948cf55e6c390b111ad8ad5))

## [2.77.3](https://github.com/sarafrika/elimika/compare/v2.77.2...v2.77.3) (2026-06-22)


### Bug Fixes

* read spring profile from deployment env ([39575e6](https://github.com/sarafrika/elimika/commit/39575e65143b6eaaceaedc5ddc8db1cc7c59b92f))

## [2.77.2](https://github.com/sarafrika/elimika/compare/v2.77.1...v2.77.2) (2026-06-22)


### Bug Fixes

* preserve server compose file during deployment ([53e87a3](https://github.com/sarafrika/elimika/commit/53e87a3f2acb4cd70c0ac90b0d5132a2d690171f))

## [2.77.1](https://github.com/sarafrika/elimika/compare/v2.77.0...v2.77.1) (2026-06-12)


### Bug Fixes

* return 404 for unknown routes and 400 for parameter type mismatches instead of 500 ([3590fdc](https://github.com/sarafrika/elimika/commit/3590fdc99beea592778de0219c020869f47b628f))

# [2.77.0](https://github.com/sarafrika/elimika/compare/v2.76.0...v2.77.0) (2026-06-11)


### Features

* add class thumbnail and promotional video uploads ([539db1d](https://github.com/sarafrika/elimika/commit/539db1d2ac944cc55060efcee9be3c0e92c5ab84))

# [2.76.0](https://github.com/sarafrika/elimika/compare/v2.75.1...v2.76.0) (2026-06-11)


### Features

* persist class session templates for schedule editing ([b66e9cc](https://github.com/sarafrika/elimika/commit/b66e9ccbd6b6e1f5a4b84f00e9be4a5e845694e0))

## [2.75.1](https://github.com/sarafrika/elimika/compare/v2.75.0...v2.75.1) (2026-06-11)


### Bug Fixes

* repair student assignment submission flow ([7896204](https://github.com/sarafrika/elimika/commit/78962048b50ba792e497c8e8851924eaf69faec4))

# [2.75.0](https://github.com/sarafrika/elimika/compare/v2.74.1...v2.75.0) (2026-06-11)


### Features

* add program review rating API ([3ac056a](https://github.com/sarafrika/elimika/commit/3ac056a4824640359ae34130433b3569f2634a66))

## [2.74.1](https://github.com/sarafrika/elimika/compare/v2.74.0...v2.74.1) (2026-06-11)


### Bug Fixes

* align document verification status with workflow status ([eadddd1](https://github.com/sarafrika/elimika/commit/eadddd1d003d9775b28a651ea67de19e3135ba52))

# [2.74.0](https://github.com/sarafrika/elimika/compare/v2.73.0...v2.74.0) (2026-06-06)


### Features

* add notification inbox and delivery workflows ([605c0df](https://github.com/sarafrika/elimika/commit/605c0df3aa431a0a63758ada0b42891a27d9144c))

# [2.73.0](https://github.com/sarafrika/elimika/compare/v2.72.1...v2.73.0) (2026-04-29)


### Bug Fixes

* resolve modulith boundary violations ([d4fe4dd](https://github.com/sarafrika/elimika/commit/d4fe4ddac8d94dd200637c9831279192928d657d))


### Features

* add lesson practice activity CRUD ([b57711c](https://github.com/sarafrika/elimika/commit/b57711cd76b61006d793b0f4921eb8fde059dac3))

## [2.72.1](https://github.com/sarafrika/elimika/compare/v2.72.0...v2.72.1) (2026-04-28)


### Bug Fixes

* validate class location type payloads ([5095220](https://github.com/sarafrika/elimika/commit/5095220628c07ec640699f9c88e47bd00c491c34))

# [2.72.0](https://github.com/sarafrika/elimika/compare/v2.71.0...v2.72.0) (2026-04-28)


### Features

* track scheduled class lifecycle and progress ([f206368](https://github.com/sarafrika/elimika/commit/f206368395fabb0a8a61f05859060891923eddef))

# [2.71.0](https://github.com/sarafrika/elimika/compare/v2.70.0...v2.71.0) (2026-04-23)


### Features

* centralize instructor and course creator document uploads ([1fee486](https://github.com/sarafrika/elimika/commit/1fee4866ea5efb8efa3e757480c852cf22621754))

# [2.70.0](https://github.com/sarafrika/elimika/compare/v2.69.1...v2.70.0) (2026-04-22)


### Bug Fixes

* align marketplace job pagination and status filters ([4f60d71](https://github.com/sarafrika/elimika/commit/4f60d71e24b581a15870d25cee2472d4d8333a06))


### Features

* add organisation marketplace class job workflow ([fee9f47](https://github.com/sarafrika/elimika/commit/fee9f470b780b5074b37d1094f0d9e2f65e09447))

## [2.69.1](https://github.com/sarafrika/elimika/compare/v2.69.0...v2.69.1) (2026-04-21)


### Bug Fixes

* keep standalone domain mappings in sync with role profiles ([e5367ee](https://github.com/sarafrika/elimika/commit/e5367ee89db54fe48913f6d6746866f88ff16343))
* paginate student enrollment views ([283ebd5](https://github.com/sarafrika/elimika/commit/283ebd5b8db0f8cadee40befffa0ab15d1cee5bf))

# [2.69.0](https://github.com/sarafrika/elimika/compare/v2.68.3...v2.69.0) (2026-04-21)


### Bug Fixes

* remove ambiguous student enrollment route ([23a5d0c](https://github.com/sarafrika/elimika/commit/23a5d0ca55d76862fd54d35db8958b7133b96869))


### Features

* add student enrollment views for instances classes and courses ([c6cfb3b](https://github.com/sarafrika/elimika/commit/c6cfb3b82c05d6c0d8543ebfd5ea12a5d50a17c7))

## [2.68.3](https://github.com/sarafrika/elimika/compare/v2.68.2...v2.68.3) (2026-04-20)


### Bug Fixes

* restore student class enrollments endpoint contract ([23805ab](https://github.com/sarafrika/elimika/commit/23805abe61d3739edafa0fd994a897eeb819e2c7))

## [2.68.2](https://github.com/sarafrika/elimika/compare/v2.68.1...v2.68.2) (2026-04-14)


### Bug Fixes

* normalize catch-all storage paths before serving uploaded media ([acd882b](https://github.com/sarafrika/elimika/commit/acd882bafb33745b95126f0fc0c10a0164df6aaf))

## [2.68.1](https://github.com/sarafrika/elimika/compare/v2.68.0...v2.68.1) (2026-04-06)


### Bug Fixes

* pin vulnerable pnpm transitive dependencies ([e3c90c2](https://github.com/sarafrika/elimika/commit/e3c90c2ed28144dc85bec32ba4cf80657f4fdc54))

# [2.68.0](https://github.com/sarafrika/elimika/compare/v2.67.1...v2.68.0) (2026-04-06)


### Bug Fixes

* resolve main branch conflicts for unified file handling ([dbb1f7c](https://github.com/sarafrika/elimika/commit/dbb1f7c9101c2f0b6eaa50a5c036d8857c22b5c0))
* serve uploaded lesson content media through preview endpoint ([45dc2f4](https://github.com/sarafrika/elimika/commit/45dc2f408852b24ee80739374539ecb534a43cec))
* standardise organisation spelling in public api ([7364fc8](https://github.com/sarafrika/elimika/commit/7364fc8952e13675eae6d1fc556ca3e2d67d32c3))
* unify api-backed file handling across application uploads ([411cdd8](https://github.com/sarafrika/elimika/commit/411cdd8c627aa248555d14dff9bcd17ee21b7bb1))


### Features

* add missing class creation metadata fields ([61b0ae4](https://github.com/sarafrika/elimika/commit/61b0ae42c9d0234aef4492dca35220e82f95f049))

## [2.67.1](https://github.com/sarafrika/elimika/compare/v2.67.0...v2.67.1) (2026-03-17)


### Bug Fixes

* serve uploaded lesson content media through preview endpoint ([c4f5b1d](https://github.com/sarafrika/elimika/commit/c4f5b1db9ecf787c22ac05b32de2fae775aaf7bb))
* standardise organisation spelling in public api ([e73f360](https://github.com/sarafrika/elimika/commit/e73f360e01d06890e2106db99181902b47ce70d0))

# [2.67.0](https://github.com/sarafrika/elimika/compare/v2.66.1...v2.67.0) (2026-03-16)


### Bug Fixes

* trigger docker build workflow from main push history ([2752513](https://github.com/sarafrika/elimika/commit/27525132be1704fe4ff9a1386cca349799585e82))


### Features

* add weighted course gradebook components and line items ([ffcf858](https://github.com/sarafrika/elimika/commit/ffcf858c6fcb76f1d484fc111d9d2578999de0d4))
* support optional meeting link in class definition payloads ([72f92fb](https://github.com/sarafrika/elimika/commit/72f92fbc5dfcb13b0bb4b94feea2321a902a44b8))
* sync class attendance into the weighted course gradebook ([f13bd66](https://github.com/sarafrika/elimika/commit/f13bd6672346333260045839e549776d8725d6bb))

## [2.66.1](https://github.com/sarafrika/elimika/compare/v2.66.0...v2.66.1) (2026-03-02)


### Bug Fixes

* derive course requirements course uuid from path only ([591a9b3](https://github.com/sarafrika/elimika/commit/591a9b37cb70a8fc287abb9217a0295f6489b2ca))

# [2.66.0](https://github.com/sarafrika/elimika/compare/v2.65.0...v2.66.0) (2026-02-24)


### Bug Fixes

* restore UserServiceImpl to version from three commits ago ([c8f59e5](https://github.com/sarafrika/elimika/commit/c8f59e5a84495c91454199dc28e33c612f4da964))


### Features

* expose document type options endpoint for profile document uploads ([001f279](https://github.com/sarafrika/elimika/commit/001f279efe260bd9e68af91edce5e043c5149f1e))

# [2.65.0](https://github.com/sarafrika/elimika/compare/v2.64.0...v2.65.0) (2026-02-16)


### Bug Fixes

* persist instructor document upload metadata during create mapping ([7309ae5](https://github.com/sarafrika/elimika/commit/7309ae5ca24a2f235bf918ba5eadd5038ef7a5ad))


### Features

* add program-aware commerce catalogue provisioning and lookup ([fa1449e](https://github.com/sarafrika/elimika/commit/fa1449e2e9d481c5bb1c25b7a2169097c213d99a))

# [2.64.0](https://github.com/sarafrika/elimika/compare/v2.63.0...v2.64.0) (2026-02-14)


### Features

* add paginated endpoint to list all class definitions ([4208112](https://github.com/sarafrika/elimika/commit/42081129a021e75b7f6b8883fea14819bb8a4600))
* enforce admin approval before course and program usage ([0f5a74b](https://github.com/sarafrika/elimika/commit/0f5a74b181fefd0d4a66b3177fadc7f9ac46eafb))

# [2.63.0](https://github.com/sarafrika/elimika/compare/v2.62.0...v2.63.0) (2026-02-10)


### Features

* support class definitions linked to training programs as first-class learning context ([110f54a](https://github.com/sarafrika/elimika/commit/110f54a2ba134a5815c7090798152536d382e43c))

# [2.62.0](https://github.com/sarafrika/elimika/compare/v2.61.0...v2.62.0) (2026-02-02)


### Bug Fixes

* auto-assign display_order when creating lesson content ([4b2de7b](https://github.com/sarafrika/elimika/commit/4b2de7b61800c21c122d907a3055eea7d5caa4a0))


### Features

* add file upload size validation and Spring Boot multipart config ([d02c1f0](https://github.com/sarafrika/elimika/commit/d02c1f0f9c6ed2567167215d6c8d5b9f4549a2c1))

# [2.61.0](https://github.com/sarafrika/elimika/compare/v2.60.0...v2.61.0) (2026-01-31)


### Bug Fixes

* add training program controller status import ([a764b60](https://github.com/sarafrika/elimika/commit/a764b60e400fe39089272e3f97e8f2619b21fb16))
* correct training program application messages ([e7f30a1](https://github.com/sarafrika/elimika/commit/e7f30a1800a5b3e16cf1e51b4dcabfc8e7bb91e1))
* skip invalid student or course references in course enrollment backfill ([87da858](https://github.com/sarafrika/elimika/commit/87da858f1631de494c0c3db1fd6621792c94a7d1))


### Features

* add training program delivery applications and restrict creation ([620cc3c](https://github.com/sarafrika/elimika/commit/620cc3c061c829323ed4729aa27ab8e674f88c49))
* add training program delivery applications and restrict creation ([f30484e](https://github.com/sarafrika/elimika/commit/f30484e7ef5a31276286cc7413bedd85f337a4e8))
* align training program ownership with course creators ([c7343e5](https://github.com/sarafrika/elimika/commit/c7343e535c5f31f86edcb4a7f2c138a45112ad09))
* align training program ownership with course creators ([785bf78](https://github.com/sarafrika/elimika/commit/785bf78b38307fa7717b0a1fd53f0a210ed883cf))

# [2.60.0](https://github.com/sarafrika/elimika/compare/v2.59.0...v2.60.0) (2026-01-30)


### Bug Fixes

* normalize order receipt createdAt before template rendering ([3e6000a](https://github.com/sarafrika/elimika/commit/3e6000a812742d87c38299034c0a51859db90bb4))
* preserve createdAt string when parsing fails ([62bb79e](https://github.com/sarafrika/elimika/commit/62bb79e6c985f3dd16055c83cdf44d52d97b262d))
* resolve createdAt normalization compile error ([eae89d9](https://github.com/sarafrika/elimika/commit/eae89d9684abac198ab3ccbeeecdc267c49d27df))
* skip invalid student or course references in course enrollment backfill ([e7d04da](https://github.com/sarafrika/elimika/commit/e7d04dae6b2ee80f514f34435b4306470fe308f2))


### Features

* add assignment attachments and submission type validation ([d9f49d6](https://github.com/sarafrika/elimika/commit/d9f49d646b23cb1f671c0ff8fa668b3191236666))
* add dev profile to allow free enrollment ([b85d85a](https://github.com/sarafrika/elimika/commit/b85d85a555c57cfa8ec410944a72a36ff75cb8f5))
* add enrolled-only course reviews with public read access ([2fa3b8a](https://github.com/sarafrika/elimika/commit/2fa3b8a09e733ef99ceaa56101f2da614b7ceca0))
* add field of study to education records ([2ffe63b](https://github.com/sarafrika/elimika/commit/2ffe63baacb4048e861ffb0da24a1b8f46e92af0))
* inherit course enrollments from class and program enrollments ([d52473f](https://github.com/sarafrika/elimika/commit/d52473f4241fc96e17fc0041c748231ae1993e91))
* sync course enrollments with class and program status changes ([fffe697](https://github.com/sarafrika/elimika/commit/fffe69749aa10bd0f1418e6af912d06dd99badd0))

# [2.59.0](https://github.com/sarafrika/elimika/compare/v2.58.0...v2.59.0) (2026-01-27)


### Features

* add analytics revenue sales and payment endpoints ([a04b319](https://github.com/sarafrika/elimika/commit/a04b319af67de0360fa9e060a364cd4896b78781))
* enable student and guardian spending analytics ([e1a01a0](https://github.com/sarafrika/elimika/commit/e1a01a0fa0d2ec469738e6000c30d6e839f48f8d))

# [2.58.0](https://github.com/sarafrika/elimika/compare/v2.57.0...v2.58.0) (2026-01-26)


### Features

* add revenue analytics dashboards by domain ([2fba231](https://github.com/sarafrika/elimika/commit/2fba231cebbe0325e7ac27fa0b8c26b440ea3629))

# [2.57.0](https://github.com/sarafrika/elimika/compare/v2.56.0...v2.57.0) (2026-01-26)


### Features

* add pageable enrollment search endpoint for flexible filters ([1742c54](https://github.com/sarafrika/elimika/commit/1742c54172e6c4db0b478a092122e8c5dcb45108))

# [2.56.0](https://github.com/sarafrika/elimika/compare/v2.55.0...v2.56.0) (2026-01-26)


### Features

* align class pricing with scheduled sessions and add cart item removal ([a208063](https://github.com/sarafrika/elimika/commit/a208063c40e4295154b0cf4a4ed45c4989e2cab7))

# [2.55.0](https://github.com/sarafrika/elimika/compare/v2.54.0...v2.55.0) (2026-01-20)


### Bug Fixes

* override js-yaml to address security advisory ([e5ae521](https://github.com/sarafrika/elimika/commit/e5ae521a3660185c2e973861a01031765d736517))


### Features

* add paginated class schedule and conflict endpoints ([1649b56](https://github.com/sarafrika/elimika/commit/1649b56c28c7c5f470d91677d5acc8e5215ef4bb))

# [2.54.0](https://github.com/sarafrika/elimika/compare/v2.53.1...v2.54.0) (2026-01-20)


### Features

* unify class definition responses with scheduling details ([383b4b9](https://github.com/sarafrika/elimika/commit/383b4b926d922e96240b5dde313174f3e9ee8cd8))

## [2.53.1](https://github.com/sarafrika/elimika/compare/v2.53.0...v2.53.1) (2026-01-13)


### Bug Fixes

* block duplicate pending training applications ([0625d1e](https://github.com/sarafrika/elimika/commit/0625d1e6484f79bd13974629c437216e0af8a5e3))

# [2.53.0](https://github.com/sarafrika/elimika/compare/v2.52.0...v2.53.0) (2026-01-13)


### Bug Fixes

* handle uuid lists in specification filters ([55d2e51](https://github.com/sarafrika/elimika/commit/55d2e51b5e26cb847a6e7c172d41c1a3213b1224))


### Features

* add course creator document uploads and require education certificates ([5d453f1](https://github.com/sarafrika/elimika/commit/5d453f1955c4acc4c9be9aacf6820405d27f9c35))
* add user wallets with ledger transactions ([ff32589](https://github.com/sarafrika/elimika/commit/ff3258967bd12a6835bf035a0f1714485e934e9b))
* verify course creator documents independently ([8d3ef3f](https://github.com/sarafrika/elimika/commit/8d3ef3fb1be67b7f71a6c0b3126ade25a8fbc949))

# [2.52.0](https://github.com/sarafrika/elimika/compare/v2.51.1...v2.52.0) (2026-01-13)


### Features

* add user_no identifier with verhoeff check digit for users ([5cb3742](https://github.com/sarafrika/elimika/commit/5cb3742c6a440f66f732ce4d56c13c4d964b0e45))

## [2.51.1](https://github.com/sarafrika/elimika/compare/v2.51.0...v2.51.1) (2026-01-08)


### Bug Fixes

* drop users phone number uniqueness constraint ([6cd9c47](https://github.com/sarafrika/elimika/commit/6cd9c47deaf8db83355e36cfab2e3a7dd4b3c329))

# [2.51.0](https://github.com/sarafrika/elimika/compare/v2.50.0...v2.51.0) (2026-01-07)


### Features

* enroll students when bookings are accepted and paid ([42a94be](https://github.com/sarafrika/elimika/commit/42a94be268d8d659dd3ce6257dba68d4131f776e))
* support training application search by course creator uuid ([8df374d](https://github.com/sarafrika/elimika/commit/8df374dbbf3f0272758510970c28d5dbb3ce3246))

# [2.50.0](https://github.com/sarafrika/elimika/compare/v2.49.0...v2.50.0) (2025-12-19)


### Features

* add instructor acceptance flow for bookings ([030b0c0](https://github.com/sarafrika/elimika/commit/030b0c00653ad5afd8eb8c6f924b64784c8790c6))

# [2.49.0](https://github.com/sarafrika/elimika/compare/v2.48.0...v2.49.0) (2025-12-18)


### Bug Fixes

* allow blocked instructor schedule status ([68812b7](https://github.com/sarafrika/elimika/commit/68812b74d4af6b652fa14f22140df4301552d351))
* keep student full name read-only ([72981c4](https://github.com/sarafrika/elimika/commit/72981c4a153f3148e7f5275799b8a96ca4f293ce))


### Features

* add booking listing and payment request endpoints ([3ec13a0](https://github.com/sarafrika/elimika/commit/3ec13a065876b7b964013637c290c86abfadc1b0))
* include student full name and bio in student responses ([08a8863](https://github.com/sarafrika/elimika/commit/08a886331a5f1d67fc6efdc6cbd8d78181820e87))

# [2.48.0](https://github.com/sarafrika/elimika/compare/v2.47.3...v2.48.0) (2025-12-11)


### Bug Fixes

* add missing list import to admin controller ([c89acc6](https://github.com/sarafrika/elimika/commit/c89acc665883cd02c5f6e0d26ef1986f04b71fbd))
* avoid storing user domains in keycloak provisioning ([b4d2638](https://github.com/sarafrika/elimika/commit/b4d263880824db742b46783a6b14cb7750969371))
* block course creator domain for organisation assignments ([715ec42](https://github.com/sarafrika/elimika/commit/715ec425adea08da58ef785b0c227656695ca7e7))
* include optional imports for domain lookups ([ffa8d74](https://github.com/sarafrika/elimika/commit/ffa8d748900ad6c2377464a1c565b092a3d5050b))


### Features

* add admin user creation flow ([6fb3e21](https://github.com/sarafrika/elimika/commit/6fb3e21bfff4b4f38dd441876a534e5477a9ec78))
* add bulk invitation uploads ([083f5cb](https://github.com/sarafrika/elimika/commit/083f5cb02da31e11e0f87f1b482259f53aa29d2e))
* create organisation users with domain assignment ([8eb6aaa](https://github.com/sarafrika/elimika/commit/8eb6aaa5dc638c044dde38fd737ddf2993d27c08))
* dedupe bulk invitation uploads ([388c676](https://github.com/sarafrika/elimika/commit/388c67601f451a8f7b8f5945aaab93fe561d7a1b))
* expose org-supported domains from user_domain ([63bfee2](https://github.com/sarafrika/elimika/commit/63bfee29c16f6ea1190b34cfbf59a58b1f486564))

## [2.47.3](https://github.com/sarafrika/elimika/compare/v2.47.2...v2.47.3) (2025-12-10)


### Bug Fixes

* add collection import for actuator timers ([a125333](https://github.com/sarafrika/elimika/commit/a1253334db681f1f5b6b3342336c59be712581f4))
* compile actuator metrics lookup ([c9258eb](https://github.com/sarafrika/elimika/commit/c9258eb6b89b34659911282952bffff074fa776c))

## [2.47.2](https://github.com/sarafrika/elimika/compare/v2.47.1...v2.47.2) (2025-12-10)


### Bug Fixes

* avoid promoting organisation admins to platform admins ([9de3e18](https://github.com/sarafrika/elimika/commit/9de3e18a4a3557189a90ed8f9ad6a6db35b242ad))

## [2.47.1](https://github.com/sarafrika/elimika/compare/v2.47.0...v2.47.1) (2025-12-10)


### Bug Fixes

* break timetable to class definition cycle ([4d80012](https://github.com/sarafrika/elimika/commit/4d800122eb2e9e32b1675073035948da2b2ce921))
* break timetable/class definition circular dependency ([f4740c5](https://github.com/sarafrika/elimika/commit/f4740c5f9f4d2decf92c36134e90e8d613dd2fd5))
* resolve timetable wiring without lazy lookup ([191f89c](https://github.com/sarafrika/elimika/commit/191f89cf03c385f8e21d7353532ef5da789d3965))

# [2.47.0](https://github.com/sarafrika/elimika/compare/v2.46.0...v2.47.0) (2025-12-10)


### Bug Fixes

* allow multi-period instructor block requests ([25f3f13](https://github.com/sarafrika/elimika/commit/25f3f13f07f5a63ccc3d3e90c6a81d1931796243))


### Features

* add instructor calendar block endpoint ([58c003c](https://github.com/sarafrika/elimika/commit/58c003c0e3f7b879a63ae542307a38d38ba8f819))
* embed class session templates with conflict handling ([a57cca0](https://github.com/sarafrika/elimika/commit/a57cca0c49def8f6ce64308a4301b4631d724afb))

# [2.46.0](https://github.com/sarafrika/elimika/compare/v2.45.0...v2.46.0) (2025-12-10)


### Bug Fixes

* allow multiple catalogue mappings per course ([5a42cd8](https://github.com/sarafrika/elimika/commit/5a42cd860e0fe48f24cefb7ec2f1dbecf909c63e))


### Features

* add paginated currency listing endpoint ([8b5737f](https://github.com/sarafrika/elimika/commit/8b5737f04f475e44d8c82f9d3b4341a89382606e))
* expose catalogue variant pricing ([b81d884](https://github.com/sarafrika/elimika/commit/b81d884f5adaf35e68818213bb632d1c357cbf90))
* paginate currency listing ([63175f0](https://github.com/sarafrika/elimika/commit/63175f07f86d6a8c9e66f40e762e27ac9c9f6626))

# [2.45.0](https://github.com/sarafrika/elimika/compare/v2.44.0...v2.45.0) (2025-12-10)


### Features

* add bookings with availability holds and payment callbacks ([762a2ad](https://github.com/sarafrika/elimika/commit/762a2add87dabf014edcb59a1285fc722f15ce06))
* support bulk blocking of availability slots ([b74c5db](https://github.com/sarafrika/elimika/commit/b74c5dbbd578fb1d71dec77a216a62287002904b))
* switch block endpoint to bulk payload ([47805b8](https://github.com/sarafrika/elimika/commit/47805b8a688a0d8eae823c5d399d114ae7621710))

# [2.44.0](https://github.com/sarafrika/elimika/compare/v2.43.0...v2.44.0) (2025-12-10)


### Features

* validate active platform currencies for carts ([54c1948](https://github.com/sarafrika/elimika/commit/54c194861835d89e5cc689a76101007dddff7350))

# [2.43.0](https://github.com/sarafrika/elimika/compare/v2.42.0...v2.43.0) (2025-12-10)


### Bug Fixes

* skip inventory gating for digital class variants ([8c2d2d3](https://github.com/sarafrika/elimika/commit/8c2d2d30380af0aaa133617e5ec638559dfa7b81))


### Features

* enforce sku pattern for internal variants ([3e422d8](https://github.com/sarafrika/elimika/commit/3e422d808b082a9237e549c4bea846d87a5e017b))

# [2.42.0](https://github.com/sarafrika/elimika/compare/v2.41.0...v2.42.0) (2025-12-04)


### Bug Fixes

* block admins from self-approving other domains ([d628ce0](https://github.com/sarafrika/elimika/commit/d628ce075477e39a12c729fbd04805fbe8166ed3))
* decouple class capacity checks from timetabling ([88198ae](https://github.com/sarafrika/elimika/commit/88198ae605fe803e845e34880d651a112bdeea4b))


### Features

* enforce class capacity and waitlist flow ([54dc382](https://github.com/sarafrika/elimika/commit/54dc38287b57b041f1288d5bc0c02338a9943e00))

# [2.41.0](https://github.com/sarafrika/elimika/compare/v2.40.0...v2.41.0) (2025-12-03)


### Bug Fixes

* align commerce catalogue search with shared pattern ([f8f743f](https://github.com/sarafrika/elimika/commit/f8f743fe779a487fe642cbb8e61d30b4be2d628e))


### Features

* allow creating catalogue mappings via API ([555e882](https://github.com/sarafrika/elimika/commit/555e8826b27c674cbf177324566ca0fab9523273))
* derive cart region via geoip fallback ([06bf0dd](https://github.com/sarafrika/elimika/commit/06bf0dd4b770e2580241872a4625a914e655fb1f))

# [2.40.0](https://github.com/sarafrika/elimika/compare/v2.39.0...v2.40.0) (2025-12-02)


### Features

* generate readable class variant skus ([efa31ec](https://github.com/sarafrika/elimika/commit/efa31ecd91c413136dbefe2f52dfb4b53be2f6f3))

# [2.39.0](https://github.com/sarafrika/elimika/compare/v2.38.1...v2.39.0) (2025-12-02)


### Bug Fixes

* allow optional user phone numbers ([a9ece75](https://github.com/sarafrika/elimika/commit/a9ece758abce385149e2599105761352dc258484))


### Features

* auto provision catalog items with visibility ([ad17a25](https://github.com/sarafrika/elimika/commit/ad17a25a0b4b064e79fbe33aa3124f7949019785))

## [2.38.1](https://github.com/sarafrika/elimika/compare/v2.38.0...v2.38.1) (2025-11-25)


### Bug Fixes

* populate internal catalog from class definitions ([4e6ff73](https://github.com/sarafrika/elimika/commit/4e6ff7370f6824fadb15f19cb46a130498e5bbc9))

# [2.38.0](https://github.com/sarafrika/elimika/compare/v2.37.0...v2.38.0) (2025-11-25)


### Bug Fixes

* allow scheduling when no availability patterns ([dea5633](https://github.com/sarafrika/elimika/commit/dea5633a4b6605326eafa70caffac624ba16fdde))
* clean availability controller annotations ([af447d1](https://github.com/sarafrika/elimika/commit/af447d1580763d7d872fb18fcbe169515351111c))
* improve API exception messaging ([85c6dc4](https://github.com/sarafrika/elimika/commit/85c6dc4c0e9b320ccd1043b34072eae0c76efebd))
* resolve modulith architecture violations ([27c8417](https://github.com/sarafrika/elimika/commit/27c84179638de98e155b8891b60acc3dbb272634))


### Features

* unify instructor calendar scheduling ([f24722f](https://github.com/sarafrika/elimika/commit/f24722fc6f072b9ca4d584fbf5156f1ccf8be39b))

# [2.37.0](https://github.com/sarafrika/elimika/compare/v2.36.0...v2.37.0) (2025-11-20)


### Bug Fixes

* expose student age gate failures ([1f48fd4](https://github.com/sarafrika/elimika/commit/1f48fd40476bde1a151c498a0cb267194a58c91b))
* resolve underscored search params ([68efc34](https://github.com/sarafrika/elimika/commit/68efc349606f93d2d52ba31cd841d94cb5c1eba9))
* use converter for proficiency levels ([23192c5](https://github.com/sarafrika/elimika/commit/23192c599e5958145b77b9d886d8748d565fd85b))


### Features

* align course creator profiles with instructor data ([34aafb6](https://github.com/sarafrika/elimika/commit/34aafb622d1efd97758990127b5e81cbd6f37180))
* capture course creator qualification records ([403ef5d](https://github.com/sarafrika/elimika/commit/403ef5dba1d2507e4b867bd50e5205368c137ba7))
* enforce training application price floors ([7e4181c](https://github.com/sarafrika/elimika/commit/7e4181c18611ba38be0e62bf818d9d0d5287fe95))
* segment rate cards by delivery modality ([0ec8d5a](https://github.com/sarafrika/elimika/commit/0ec8d5a0a1935e0dc17ebda3bc9284d4f864f366))
* surface keycloak admin events in stats ([46524a6](https://github.com/sarafrika/elimika/commit/46524a6b5ddd8db57636249a8b1e2ce044606ab9))

# [2.36.0](https://github.com/sarafrika/elimika/compare/v2.35.1...v2.36.0) (2025-11-18)


### Features

* email receipts after paid orders ([9e04a6b](https://github.com/sarafrika/elimika/commit/9e04a6bdabd5a059a13fa3c96f6225ba92120cd1))

## [2.35.1](https://github.com/sarafrika/elimika/compare/v2.35.0...v2.35.1) (2025-11-18)


### Bug Fixes

* align instructor reviews migration with class enrollments ([f910174](https://github.com/sarafrika/elimika/commit/f910174bb23db128e94e90eaba6709ec8e1a1874))

# [2.35.0](https://github.com/sarafrika/elimika/compare/v2.34.0...v2.35.0) (2025-11-18)


### Bug Fixes

* break commerce modulith cycle via order completion event ([5002689](https://github.com/sarafrika/elimika/commit/5002689755a922d18158068d549b6c1553ea531e))
* loosen catalog provisioning dependency to satisfy modulith ([56c9380](https://github.com/sarafrika/elimika/commit/56c9380dccd63d860d581481eed7d14977e07909))
* persist instructor skill proficiency enum correctly ([854ec92](https://github.com/sarafrika/elimika/commit/854ec9275c6522588bca24829c18c9eab1ee015b))
* remove course dependency from catalog provisioning ([99e51ff](https://github.com/sarafrika/elimika/commit/99e51ff9fbc9805d88163d30ffb6c5542f8f5014))
* remove paywall spi cycle and update references ([9ef3bc7](https://github.com/sarafrika/elimika/commit/9ef3bc7cd529a4e01c4656c12b7718804f6ed50a))
* resolve modulith architecture violations ([769d677](https://github.com/sarafrika/elimika/commit/769d67785fd48b458ee5a003fd8d532da0c9b264))
* restore instructor review classes ([780d77d](https://github.com/sarafrika/elimika/commit/780d77d7872db2b40fe52571c24b54b4119ab0ef))
* update class catalog listener to new event fields ([be0165f](https://github.com/sarafrika/elimika/commit/be0165fc60247bcb61a3a2c708bb4de874e57f02))


### Features

* add class location coordinates and datetime defaults ([34c2a40](https://github.com/sarafrika/elimika/commit/34c2a40d9773251d8cb35f4a25c68dd319b05009))
* add lesson media uploads, instructor reviews, and private bookings ([056a6e2](https://github.com/sarafrika/elimika/commit/056a6e25cc82198abe9bd3ec694eba45c2be8dee))
* enable internal commerce checkout and paywall ([cc1acda](https://github.com/sarafrika/elimika/commit/cc1acda54f2bbb7fa21bedc414ba18dc8fc6b9ac))
* expose class enrollments to instructors ([7e4f97d](https://github.com/sarafrika/elimika/commit/7e4f97df3313dcc08c631bd080d930f8ebce8cde))

# [2.34.0](https://github.com/sarafrika/elimika/compare/v2.33.0...v2.34.0) (2025-11-10)


### Features

* add system rule governance and age gating ([550959d](https://github.com/sarafrika/elimika/commit/550959da300dbf03d831ee816a3b1d19a6a56c80))
* enforce visibility, session format, and rate cards ([fb7966e](https://github.com/sarafrika/elimika/commit/fb7966edbfe915b82688e647758c03abc48cbe2f))

# [2.33.0](https://github.com/sarafrika/elimika/compare/v2.32.0...v2.33.0) (2025-11-10)


### Features

* enable guardian dashboard access with parent domain and frontend guide ([56e5e59](https://github.com/sarafrika/elimika/commit/56e5e59ddb3b3df47486e77a0687e218b224a63d))

# [2.32.0](https://github.com/sarafrika/elimika/compare/v2.31.1...v2.32.0) (2025-11-05)


### Features

* add admin dashboard activity feed ([040932f](https://github.com/sarafrika/elimika/commit/040932fe02e65f4eb3d0365b421cb50a96c6a8f1))

## [2.31.1](https://github.com/sarafrika/elimika/compare/v2.31.0...v2.31.1) (2025-11-03)


### Bug Fixes

* align instructor document status enum mapping ([cffe068](https://github.com/sarafrika/elimika/commit/cffe06898c6911b680b2cfb805c5bf2fa2dd280e))

# [2.31.0](https://github.com/sarafrika/elimika/compare/v2.30.2...v2.31.0) (2025-11-03)


### Bug Fixes

* block instructor impersonation and hide cancelled schedules ([6da62ea](https://github.com/sarafrika/elimika/commit/6da62ea818d56b2f3feb2c5e51a5332b6f52a2c1))


### Features

* enroll students across all scheduled class sessions ([2be0742](https://github.com/sarafrika/elimika/commit/2be07429e83c063a92f3b6dba21051b734ac0fdc))

## [2.30.2](https://github.com/sarafrika/elimika/compare/v2.30.1...v2.30.2) (2025-10-31)


### Bug Fixes

* add missing spring-boot-starter-actuator dependency ([7946519](https://github.com/sarafrika/elimika/commit/7946519623c3c0ab69d9a07479fbc0cdcac56bef))

## [2.30.1](https://github.com/sarafrika/elimika/compare/v2.30.0...v2.30.1) (2025-10-31)


### Bug Fixes

* resolve thread-safety issue in GenericSpecificationBuilder ([bd6e543](https://github.com/sarafrika/elimika/commit/bd6e54338b2aca4236cc603e530baff80077af2d))

# [2.30.0](https://github.com/sarafrika/elimika/compare/v2.29.3...v2.30.0) (2025-10-31)


### Features

* configure Spring Boot Actuator endpoints ([0eb25be](https://github.com/sarafrika/elimika/commit/0eb25be3094f0fd0ecdb2cb43ca8b18eb6b58ca6))

## [2.29.3](https://github.com/sarafrika/elimika/compare/v2.29.2...v2.29.3) (2025-10-31)


### Bug Fixes

* correct SQL errors in currencies migration ([3388504](https://github.com/sarafrika/elimika/commit/338850469dd60178b8742cd88bd77a04a0169a8c))

## [2.29.2](https://github.com/sarafrika/elimika/compare/v2.29.1...v2.29.2) (2025-10-31)


### Bug Fixes

* correct SQL syntax errors in currencies migration ([23abe91](https://github.com/sarafrika/elimika/commit/23abe91ad30e5c27586545880ab196764193e6e9))

## [2.29.1](https://github.com/sarafrika/elimika/compare/v2.29.0...v2.29.1) (2025-10-31)


### Bug Fixes

* correct Mermaid diagram syntax in ClassAssessmentsFrontendGuide ([b68083f](https://github.com/sarafrika/elimika/commit/b68083f6d78df8ff61c9a483a7cf6c16c1b79926))
* escape single quote in Tongan Pa'anga currency name ([3f08879](https://github.com/sarafrika/elimika/commit/3f0887996172e7f02ce9592b3f6a9577a4cd3882))

# [2.29.0](https://github.com/sarafrika/elimika/compare/v2.28.1...v2.29.0) (2025-10-30)


### Bug Fixes

* improve error message for duplicate course training applications ([d723391](https://github.com/sarafrika/elimika/commit/d72339104d3ad2ee16cfeb275c2797c50c3dcd63))
* resolve circular dependency between notifications and tenancy modules ([8d6e538](https://github.com/sarafrika/elimika/commit/8d6e5389c1ecd7631af735a771e583d3962d2c52))


### Features

* add class-level assessment scheduling with notifications ([f2d5674](https://github.com/sarafrika/elimika/commit/f2d5674b21cd25b4eaacfaffba3268a6baf7da50))
* centralize currency management and enforce platform defaults ([e04a2c9](https://github.com/sarafrika/elimika/commit/e04a2c972926258907c4bf01fd7a07ca75251be1))
* remove lesson duration estimates from lessons ([a5f687d](https://github.com/sarafrika/elimika/commit/a5f687d315fc0d2e4fc5b00dea76c73e3a119940))

## [2.28.1](https://github.com/sarafrika/elimika/compare/v2.28.0...v2.28.1) (2025-10-28)


### Bug Fixes

* make course training application constraints case-insensitive ([95cf511](https://github.com/sarafrika/elimika/commit/95cf511f20fc58c6d1b931d67dd34c6a3ea42176))

# [2.28.0](https://github.com/sarafrika/elimika/compare/v2.27.0...v2.28.0) (2025-10-24)


### Features

* add course training application approvals ([5b7596f](https://github.com/sarafrika/elimika/commit/5b7596f729e48649bc848d60cd5946b1a14f9fc2))

# [2.27.0](https://github.com/sarafrika/elimika/compare/v2.26.4...v2.27.0) (2025-10-24)


### Features

* rename class enrollment persistence to class_enrollments and document utc workflow ([3456fc9](https://github.com/sarafrika/elimika/commit/3456fc995237d5996a49345c3b2750fef02062cf))

## [2.26.4](https://github.com/sarafrika/elimika/compare/v2.26.3...v2.26.4) (2025-10-24)


### Bug Fixes

* achieve full Spring Modulith compliance ([fa26822](https://github.com/sarafrika/elimika/commit/fa26822af332541e1ac9e4b64d06bbeb34987ce1))

## [2.26.3](https://github.com/sarafrika/elimika/compare/v2.26.2...v2.26.3) (2025-10-23)


### Bug Fixes

* correct keycloak server url sample env ([12c8101](https://github.com/sarafrika/elimika/commit/12c81018324adce335ec6b9890c406d640835bb8))

## [2.26.2](https://github.com/sarafrika/elimika/compare/v2.26.1...v2.26.2) (2025-10-20)


### Bug Fixes

* correct Jakarta imports and method names in test files ([86af3c3](https://github.com/sarafrika/elimika/commit/86af3c3036f6fe655ab9baecb54ff60fa2889f17))

## [2.26.1](https://github.com/sarafrika/elimika/compare/v2.26.0...v2.26.1) (2025-10-18)


### Bug Fixes

* properly serialize UserRepresentation in getUserById logging ([663e6aa](https://github.com/sarafrika/elimika/commit/663e6aa4ac2bfe85f93d02acbb6b6a57884603d9))

# [2.26.0](https://github.com/sarafrika/elimika/compare/v2.25.0...v2.26.0) (2025-10-18)


### Bug Fixes

* expose course creator user domain ([eee246f](https://github.com/sarafrika/elimika/commit/eee246f96957b89d6208b265ead28bbaf46d7e2c))


### Features

* add course training requirements and pricing governance ([de09e8b](https://github.com/sarafrika/elimika/commit/de09e8b34455e83b14a263ac0504d59b8fc0aa59))

# [2.25.0](https://github.com/sarafrika/elimika/compare/v2.24.0...v2.25.0) (2025-10-16)


### Bug Fixes

* add missing Keycloak configuration to application.yaml ([df61a7a](https://github.com/sarafrika/elimika/commit/df61a7af54eb628cd373190616481d6fb4252e69))


### Features

* add enhanced search functionality for course module ([86beace](https://github.com/sarafrika/elimika/commit/86beace8480932b95a61f105477c979c73a1b8ec))

# [2.24.0](https://github.com/sarafrika/elimika/compare/v2.23.1...v2.24.0) (2025-10-16)


### Features

* enhance user search with domain filtering and JPA relationships ([c39d1fd](https://github.com/sarafrika/elimika/commit/c39d1fd842789b2b421fc6503a856685610a3433))

## [2.23.1](https://github.com/sarafrika/elimika/compare/v2.23.0...v2.23.1) (2025-10-10)


### Bug Fixes

* remove manual catalog creation endpoint ([c571465](https://github.com/sarafrika/elimika/commit/c5714654ac14a9b40f56515b27aedbb916f1002d))

# [2.23.0](https://github.com/sarafrika/elimika/compare/v2.22.0...v2.23.0) (2025-10-10)


### Features

* enforce commerce paywall before class enrollment ([cae1223](https://github.com/sarafrika/elimika/commit/cae122395eea72fcf265375e4aad15c07172d262))
* enforce commerce paywall before class enrollment ([2d6da05](https://github.com/sarafrika/elimika/commit/2d6da05e01eec582d830df35e6441dce60bac160))
* enforce commerce paywall before class enrollment ([2a791f8](https://github.com/sarafrika/elimika/commit/2a791f8d7b19e8758fce6fb3037ffe21096811f5))

# [2.22.0](https://github.com/sarafrika/elimika/compare/v2.21.0...v2.22.0) (2025-10-10)


### Features

* add request audit logging ([972cbbb](https://github.com/sarafrika/elimika/commit/972cbbbd7b8522f89d7a83d6148f0d8c57d7695a))

# [2.21.0](https://github.com/sarafrika/elimika/compare/v2.20.0...v2.21.0) (2025-10-10)


### Bug Fixes

* normalize commerce DTO JSON mapping and domain checks ([7e9c1e8](https://github.com/sarafrika/elimika/commit/7e9c1e8e03f85da2354ec4b1c69f18548da39096))
* Replace role-based authorization with domain-based security services ([067790f](https://github.com/sarafrika/elimika/commit/067790f245fc6b4650a9e7e90e6a2f8352925a6f))


### Features

* add commerce cart and order APIs backed by Medusa ([8012945](https://github.com/sarafrika/elimika/commit/80129453f48e5ccfb74d25ee5a1a10b2a9ff4e86))

# [2.20.0](https://github.com/sarafrika/elimika/compare/v2.19.0...v2.20.0) (2025-10-03)


### Features

* Implement course ownership authorization for updateCourse endpoint ([7603537](https://github.com/sarafrika/elimika/commit/7603537b1e3c3e31798c2f5955b0f6cbba79f8c5))

# [2.19.0](https://github.com/sarafrika/elimika/compare/v2.18.2...v2.19.0) (2025-10-03)


### Bug Fixes

* resolve compilation errors in availability module ([78f4faa](https://github.com/sarafrika/elimika/commit/78f4faacd403bd32ab3a5eaa01d50db0ddcc7365))


### Features

* Add flexible search endpoint for availability queries ([e5dcb5b](https://github.com/sarafrika/elimika/commit/e5dcb5b5b780f357934660e19327ec07c1b61918))

## [2.18.2](https://github.com/sarafrika/elimika/compare/v2.18.1...v2.18.2) (2025-09-30)


### Bug Fixes

* Drop chk_course_owner constraint before updating courses ([f67f8b8](https://github.com/sarafrika/elimika/commit/f67f8b89b1a3816d416f7cc525183f1bd8121cf6))

## [2.18.1](https://github.com/sarafrika/elimika/compare/v2.18.0...v2.18.1) (2025-09-30)


### Bug Fixes

* Migrate existing course data before removing instructor_uuid column ([2773936](https://github.com/sarafrika/elimika/commit/2773936261cf0fecc33c4c232ca3d8acc4088467))

# [2.18.0](https://github.com/sarafrika/elimika/compare/v2.17.0...v2.18.0) (2025-09-30)


### Features

* Add course creator domain and refactor course ownership ([682c252](https://github.com/sarafrika/elimika/commit/682c25222957ba4b6549b446011048bba1a41c71))

# [2.17.0](https://github.com/sarafrika/elimika/compare/v2.16.0...v2.17.0) (2025-09-16)


### Features

* Add instructor verification system with admin approval workflow ([9541d09](https://github.com/sarafrika/elimika/commit/9541d094497c7699b9b7e85f0b48566429aecf69))
* Add organization verification system with admin approval workflow ([cb7f89a](https://github.com/sarafrika/elimika/commit/cb7f89a9722d235f5001ff7f97a0f6c8a4cd4a41))

# [2.16.0](https://github.com/sarafrika/elimika/compare/v2.15.0...v2.16.0) (2025-09-16)


### Features

* Add @JsonProperty annotations to admin DTOs for snake_case API documentation ([d24d7f7](https://github.com/sarafrika/elimika/commit/d24d7f7223af9260e0d23fa3f0b4576507147786))

# [2.15.0](https://github.com/sarafrika/elimika/compare/v2.14.0...v2.15.0) (2025-09-15)


### Features

* **admin:** Add comprehensive system admin management ([02591de](https://github.com/sarafrika/elimika/commit/02591de22bea7b2ff91418c159aab99cb55d3852))

# [2.14.0](https://github.com/sarafrika/elimika/compare/v2.13.0...v2.14.0) (2025-09-09)


### Features

* **api:** Improve API clarity and documentation ([1feac42](https://github.com/sarafrika/elimika/commit/1feac429941dc0294b0ae4f3abbf730a0f327527))

# [2.13.0](https://github.com/sarafrika/elimika/compare/v2.12.0...v2.13.0) (2025-09-06)


### Features

* **classes:** implement Google Calendar-like recurring class scheduling ([9247070](https://github.com/sarafrika/elimika/commit/9247070be621ef5bdca2acdf98a52beb94e4103d))

# [2.12.0](https://github.com/sarafrika/elimika/compare/v2.11.0...v2.12.0) (2025-09-05)


### Features

* **availability:** add instructor availability management module ([398373e](https://github.com/sarafrika/elimika/commit/398373ea6c3d6fe2d84ca83398fc1afc3d8e903d))
* **timetabling:** add complete timetabling and scheduling module ([f8e5e7b](https://github.com/sarafrika/elimika/commit/f8e5e7b91d5257e14ab94de74fdaf42f094275ba))

# [2.11.0](https://github.com/sarafrika/elimika/compare/v2.10.0...v2.11.0) (2025-09-05)


### Features

* **db:** add audit fields to recurrence patterns table ([19a7e92](https://github.com/sarafrika/elimika/commit/19a7e92e6ba7c1c6f6148c3c9695ab8b1eb44e93))

# [2.10.0](https://github.com/sarafrika/elimika/compare/v2.9.1...v2.10.0) (2025-09-05)


### Features

* **assets:** organize and clean up logo files ([cf05285](https://github.com/sarafrika/elimika/commit/cf0528591e45844f267f47ccffa890db266228cf))
* **classes:** implement comprehensive class definition module ([5802438](https://github.com/sarafrika/elimika/commit/5802438533d7759c8154f03cde5a78d68085c76c))
* **docs:** update notification guide for developers ([6ae897c](https://github.com/sarafrika/elimika/commit/6ae897c119d8829ed104a3ca7eae3a1c9e4c88c2))
* **email:** add Elimika logo and Sarafrika branding to email templates ([1464327](https://github.com/sarafrika/elimika/commit/1464327d51734ae3a0cdb39f9a6a3042c947d861))
* **notifications:** attach full-color logos to all email templates ([2c22704](https://github.com/sarafrika/elimika/commit/2c22704644f1b5e7f75793c376c5b2abd8023057))

## [2.9.1](https://github.com/sarafrika/elimika/compare/v2.9.0...v2.9.1) (2025-09-05)


### Bug Fixes

* **notifications:** resolve DeliveryStatus enum mapping ClassCastException ([5f4fefa](https://github.com/sarafrika/elimika/commit/5f4fefac572aabd3120e3a1f7e47fe2904e74d78))

# [2.9.0](https://github.com/sarafrika/elimika/compare/v2.8.3...v2.9.0) (2025-09-04)


### Features

* **docs:** create admin dashboard development guide ([fdb6a87](https://github.com/sarafrika/elimika/commit/fdb6a87817974c9168b38fa76075df71a73f8793))

## [2.8.3](https://github.com/sarafrika/elimika/compare/v2.8.2...v2.8.3) (2025-09-01)


### Bug Fixes

* **notifications:** Update repository interfaces to match BaseEntity schema ([46180f2](https://github.com/sarafrika/elimika/commit/46180f2c35f64b3f87f5614e550e2c7d9ca0ee8c))

## [2.8.2](https://github.com/sarafrika/elimika/compare/v2.8.1...v2.8.2) (2025-09-01)


### Bug Fixes

* **migrations:** Rename notification schema fixes with correct timestamps ([38dd2eb](https://github.com/sarafrika/elimika/commit/38dd2eb4fda1884ca7fa2e11076e53926d92ce4b))

## [2.8.1](https://github.com/sarafrika/elimika/compare/v2.8.0...v2.8.1) (2025-09-01)


### Bug Fixes

* **notifications:** Fix database schema to match BaseEntity expectations ([ad4ee74](https://github.com/sarafrika/elimika/commit/ad4ee7489ef91c15a578c2cfc559c00e4fcf9b6d))

# [2.8.0](https://github.com/sarafrika/elimika/compare/v2.7.0...v2.8.0) (2025-09-01)


### Features

* **course:** Remove course bundling system completely ([1b22096](https://github.com/sarafrika/elimika/commit/1b22096f6418d5394fdbe15ce40c61ad8e766882))
* **notifications:** Implement Spring Modulith notification system ([8d29d3c](https://github.com/sarafrika/elimika/commit/8d29d3ce7e5b59722bdeebfb3ebff25de25cd43f))

# [2.7.0](https://github.com/sarafrika/elimika/compare/v2.6.0...v2.7.0) (2025-09-01)


### Bug Fixes

* **course:** Resolve compilation errors in course bundling system ([cdac5e6](https://github.com/sarafrika/elimika/commit/cdac5e6670ba0f522b789ff11b3d9fb241a8f96b))


### Features

* **course:** Add course bundling system with independent pricing ([08ef3a5](https://github.com/sarafrika/elimika/commit/08ef3a529a13e75a016630f0ec1a367e6912b3cd))

# [2.6.0](https://github.com/sarafrika/elimika/compare/v2.5.2...v2.6.0) (2025-08-29)


### Bug Fixes

* **course:** Correct AttributeConverter usage in Quiz model ([209511a](https://github.com/sarafrika/elimika/commit/209511a72795140d7a88b317075c25de11b0fe83))
* **tenancy:** Correct method name in InvitationFactory ([90269dc](https://github.com/sarafrika/elimika/commit/90269dc90461dd58f76bef39805e1fd51b327fe2))


### Features

* **invitations:** Add React frontend integration and enhanced invitation system ([2acf6d3](https://github.com/sarafrika/elimika/commit/2acf6d3a74f571cd4078ce53e2a6490bd1305e84))

## [2.5.2](https://github.com/sarafrika/elimika/compare/v2.5.1...v2.5.2) (2025-08-29)


### Bug Fixes

* **email:** Correct email template paths for consistent template resolution ([ebb0520](https://github.com/sarafrika/elimika/commit/ebb05209036f2ba166e7021eefac058ed994dad8))

## [2.5.1](https://github.com/sarafrika/elimika/compare/v2.5.0...v2.5.1) (2025-08-29)


### Bug Fixes

* **tenancy:** Correct InvitationStatusConverter usage and @Builder.Default warning ([748ca51](https://github.com/sarafrika/elimika/commit/748ca516f5a689982a2c0903b52671cdf4964ce4))
* **tenancy:** Resolve ClassCastException for InvitationStatus enum ([80f4db7](https://github.com/sarafrika/elimika/commit/80f4db7277b5be3a2993f58193bf9c7ae96d375e))

# [2.5.0](https://github.com/sarafrika/elimika/compare/v2.4.0...v2.5.0) (2025-08-29)


### Bug Fixes

* Load organization affiliations in getAllUsers ([ca131e5](https://github.com/sarafrika/elimika/commit/ca131e500b800a47ffd2c1570fc2cff33d88d6e3))


### Features

* Add slug and coordinates to OrganisationDTO ([17454e4](https://github.com/sarafrika/elimika/commit/17454e4342767bbbe595b5a7218bd31a4a2b157d))
* Add slug and coordinates to OrganisationDTO ([307b765](https://github.com/sarafrika/elimika/commit/307b7657dc14209c5141438e675ffa5d4b364629))
* **invitations:** Refactor invitation creation API and add documentation ([55ad177](https://github.com/sarafrika/elimika/commit/55ad1778a92b33026b6c8ff45bcac74c2a5b8898))

# [2.4.0](https://github.com/sarafrika/elimika/compare/v2.3.0...v2.4.0) (2025-08-29)


### Features

* Assign organization creator as admin instead of organisation_user ([6bdded6](https://github.com/sarafrika/elimika/commit/6bdded683cae2fce18042d91d1bf24b4c43a63fe))

# [2.3.0](https://github.com/sarafrika/elimika/compare/v2.2.0...v2.3.0) (2025-08-29)


### Features

* Add automatic creator assignment for organization creation ([a0794de](https://github.com/sarafrika/elimika/commit/a0794dedd8b5365478956a4290c8b38fcffc139a))

# [2.2.0](https://github.com/sarafrika/elimika/compare/v2.1.1...v2.2.0) (2025-08-29)


### Bug Fixes

* Resolve compilation errors in user service and invitation entity ([470e68f](https://github.com/sarafrika/elimika/commit/470e68febb1782603c152f3be2c0c1f23afb4505))


### Features

* Add organization affiliations to user profile ([dcd5db2](https://github.com/sarafrika/elimika/commit/dcd5db2ab8952912f3550cd8f60802996fc52b6d))
* Configure Checkstyle with Google checks and add GitHub Actions workflow ([ca261b1](https://github.com/sarafrika/elimika/commit/ca261b1643640bd96c771789b0d0bc50f8690e8d))

## [2.1.1](https://github.com/sarafrika/elimika/compare/v2.1.0...v2.1.1) (2025-08-28)


### Bug Fixes

* Remove obsolete grading level methods from repository ([12c02d3](https://github.com/sarafrika/elimika/commit/12c02d3dd86fcf8bed36cfbd6d252944d111abc7))

# [2.1.0](https://github.com/sarafrika/elimika/compare/v2.0.2...v2.1.0) (2025-08-28)


### Bug Fixes

* Correct DTO and factory for rubric scoring ([5c63ac1](https://github.com/sarafrika/elimika/commit/5c63ac1673f461a7d5b00be4ea94ee31cc9ef4be))
* Resolve compilation errors after decoupling rubric scoring ([2a8109c](https://github.com/sarafrika/elimika/commit/2a8109c374b433784c1b13150b3d4fd12497c989))


### Features

* Decouple rubric scoring from grading levels ([146e4ec](https://github.com/sarafrika/elimika/commit/146e4ec582d91f11a0ba356a29eca20be0d5aa36))

## [2.0.2](https://github.com/sarafrika/elimika/compare/v2.0.1...v2.0.2) (2025-08-28)


### Bug Fixes

* use correct scoring level UUID in matrix cell updates ([5dcdf4d](https://github.com/sarafrika/elimika/commit/5dcdf4d417e594d4bef6fa278992c280ea4aa0bd))

## [2.0.1](https://github.com/sarafrika/elimika/compare/v2.0.0...v2.0.1) (2025-08-27)


### Bug Fixes

* resolve circular dependency between RubricCriteriaService and RubricMatrixService ([dbba3c3](https://github.com/sarafrika/elimika/commit/dbba3c3f8adade2dfc8468442dce9c48a880d49e))

# [2.0.0](https://github.com/sarafrika/elimika/compare/v1.5.3...v2.0.0) (2025-08-27)


### Bug Fixes

* remove non-existent fields from findPopularPublicRubrics query ([8f71887](https://github.com/sarafrika/elimika/commit/8f7188731d71e683ec8708194d8225b9e00e6bb1))
* update TrainingBranchDTO constructor calls for new POC fields ([a3c9fa1](https://github.com/sarafrika/elimika/commit/a3c9fa101789d8308f46f3cd99b7a0b46d3aeeea))


### Code Refactoring

* remove Keycloak organization integration and code generation ([6ebffff](https://github.com/sarafrika/elimika/commit/6ebffff5d3c6de5f7ba62bd31d90de29167f5181))


### Features

* add independent POC fields to training branches ([d6e2f0b](https://github.com/sarafrika/elimika/commit/d6e2f0bfaed97bbcf42909cd402080c0d29c865c))
* implement bidirectional user synchronization with Keycloak ([d4c6bba](https://github.com/sarafrika/elimika/commit/d4c6bba15c9051e41387335877508b1593cbe6fa))


### BREAKING CHANGES

* Organisation entity no longer includes code, domain, or keycloakId fields. Keycloak organization integration has been completely removed.

## [1.5.3](https://github.com/sarafrika/elimika/compare/v1.5.2...v1.5.3) (2025-08-18)


### Bug Fixes

* resolve null pointer exceptions and type casting errors in UserServiceImpl createUser method ([50c2a8b](https://github.com/sarafrika/elimika/commit/50c2a8be524b585016e35ff4e7394f5121e87266))

## [1.5.2](https://github.com/sarafrika/elimika/compare/v1.5.1...v1.5.2) (2025-08-13)


### Bug Fixes

* Add missing update_updated_at_column function for database triggers ([55e1ec0](https://github.com/sarafrika/elimika/commit/55e1ec0304cb44b55c8c6c206e31328fdc64c474))
* **api:** Fixing api response to match existing structure ([cbada50](https://github.com/sarafrika/elimika/commit/cbada50392cd63d2dc9d6cd492024ed1016ec399))

## [1.5.1](https://github.com/sarafrika/elimika/compare/v1.5.0...v1.5.1) (2025-08-13)


### Bug Fixes

* Complete rubric decoupling from courses to enable reusability ([36e3a64](https://github.com/sarafrika/elimika/commit/36e3a643f2bcd768e3fa1edfd7790e874dc1f4fd))

# [1.5.0](https://github.com/sarafrika/elimika/compare/v1.4.1...v1.5.0) (2025-08-13)


### Features

* Update semantic release to depend on build workflow success ([4d6d26a](https://github.com/sarafrika/elimika/commit/4d6d26af44affa49303f04a337343fecdccb1c7f))

## [1.4.1](https://github.com/sarafrika/elimika/compare/v1.4.0...v1.4.1) (2025-08-13)


### Bug Fixes

* Resolve compilation errors in rubric matrix implementation ([242d778](https://github.com/sarafrika/elimika/commit/242d7785130cf1b071c30c542b98b90fb8a49c7c))

# [1.4.0](https://github.com/sarafrika/elimika/compare/v1.3.0...v1.4.0) (2025-08-13)


### Features

* Add rubric matrix support with custom scoring levels ([a8a2d1e](https://github.com/sarafrika/elimika/commit/a8a2d1e2bebbec2568f8635c6d142e5836ba1ea8))

# [1.3.0](https://github.com/sarafrika/elimika/compare/v1.2.0...v1.3.0) (2025-08-13)


### Features

* Add weighted evaluation support to assessment rubrics ([166304c](https://github.com/sarafrika/elimika/commit/166304c85ccbfa768ebe472b14867a36b87fb5f4))

# [1.2.0](https://github.com/sarafrika/elimika/compare/v1.1.0...v1.2.0) (2025-08-13)


### Features

* Add APIs for course rubrics ([df1a142](https://github.com/sarafrika/elimika/commit/df1a142be5b0c4bd495fd37a09d7a433948f2b54))

# [1.1.0](https://github.com/sarafrika/elimika/compare/v1.0.9...v1.1.0) (2025-08-13)


### Features

* Add APIs for course rubrics ([46f2953](https://github.com/sarafrika/elimika/commit/46f2953887c0b453a9d1a9a0db525701fc73ea6b))

## [1.0.9](https://github.com/sarafrika/elimika/compare/v1.0.8...v1.0.9) (2025-08-11)


### Bug Fixes

* **api:** Fixing api response to match existing structure ([e59f27e](https://github.com/sarafrika/elimika/commit/e59f27e7d5b268047b8e5ea29a59f1d6bfbb882d))

## [1.0.8](https://github.com/sarafrika/elimika/compare/v1.0.7...v1.0.8) (2025-08-09)


### Bug Fixes

* **dto:** Added status on training program status ([10e3215](https://github.com/sarafrika/elimika/commit/10e3215920f9460a8970e30738373d111440ebdb))

## [1.0.7](https://github.com/sarafrika/elimika/compare/v1.0.6...v1.0.7) (2025-07-28)


### Bug Fixes

* Profile Image Upload Fix ([981037a](https://github.com/sarafrika/elimika/commit/981037ac7e917fd9f94c8580f74280c1f6a1b4b0))

## [1.0.6](https://github.com/sarafrika/elimika/compare/v1.0.5...v1.0.6) (2025-07-28)


### Bug Fixes

* Profile Image Upload Fix ([3108a27](https://github.com/sarafrika/elimika/commit/3108a27dd208accd3478393f9d881a762e0b63d8))

## [1.0.5](https://github.com/sarafrika/elimika/compare/v1.0.4...v1.0.5) (2025-07-28)


### Bug Fixes

* Check is course has active enrollments during course unpublishing ([0f2e72c](https://github.com/sarafrika/elimika/commit/0f2e72ca9762a68e4622b2fadbe9d885d182968f))

## [1.0.4](https://github.com/sarafrika/elimika/compare/v1.0.3...v1.0.4) (2025-07-27)


### Bug Fixes

* Ensuring update Fields method in UserServiceImpl.java handle all fields from the DTO ([5c5a355](https://github.com/sarafrika/elimika/commit/5c5a355064b9448b59d72cd5075cb40b3672ed62))

## [1.0.3](https://github.com/sarafrika/elimika/compare/v1.0.2...v1.0.3) (2025-07-26)


### Bug Fixes

* provide target type parameter for PostgreSQL CAST function ([b825074](https://github.com/sarafrika/elimika/commit/b825074205584ac15f7c48e58d1a3ac5f34ec57f))

## [1.0.2](https://github.com/sarafrika/elimika/compare/v1.0.1...v1.0.2) (2025-07-26)


### Bug Fixes

* provide target type parameter for PostgreSQL CAST function ([5c9f10e](https://github.com/sarafrika/elimika/commit/5c9f10eb4b6d1e3c81488a766fc289524853638b))

## [1.0.1](https://github.com/sarafrika/elimika/compare/v1.0.0...v1.0.1) (2025-07-26)


### Bug Fixes

* add universal string casting for all field types in LIKE operations ([135d1e5](https://github.com/sarafrika/elimika/commit/135d1e5220a0dc773741af8bf41b56c2d24a64de))

# 1.0.0 (2025-07-26)


* chore!: remove course definitions from database schema and seeded data scripts ([cd34c9a](https://github.com/sarafrika/elimika/commit/cd34c9a718abf5ab09c33bb420c60f1378d2e8a6))
* feat!: implement many-to-many relationship between courses and categories ([918bb1b](https://github.com/sarafrika/elimika/commit/918bb1bdf0cebf59bfff1e779218fec490b5914a))
* refactor!: remove course definitions from database schema ([68bf69a](https://github.com/sarafrika/elimika/commit/68bf69a6468049c1716989098b2bc27b803fc8e6))
* refactor!: remove course definitions from database schema ([034d677](https://github.com/sarafrika/elimika/commit/034d6773e8be2caedae2e4782cb44abf994128ab))
* refactor!: remove redundant course category management endpoints ([b9414df](https://github.com/sarafrika/elimika/commit/b9414dfeebe7a503801c3d8d9752d63fe0c2c9e7))


### Bug Fixes

* .github action workflow fixed ([6e3d60c](https://github.com/sarafrika/elimika/commit/6e3d60c45df4474bee998c3c39facf5a44396050))
* .github action workflow fixed ([4fff73c](https://github.com/sarafrika/elimika/commit/4fff73cd3db3cd4569d54566cc49150802a093f9))
* add @Query annotations for ContentTypeRepository array operations ([601c1d4](https://github.com/sarafrika/elimika/commit/601c1d47c6ebd836c3402f04d16b67b4747b6562))
* add ContentStatus converter and update API documentation ([4f275d1](https://github.com/sarafrika/elimika/commit/4f275d12df969bd297bdad1e59af2f8770d150c1))
* add licence_no field to OrganisationDTO and factory ([f29dd66](https://github.com/sarafrika/elimika/commit/f29dd6647c9bc4348541756ee6e417adf6d5737a))
* add missing status field to TrainingProgram entity and database schema ([552e237](https://github.com/sarafrika/elimika/commit/552e237c0426d96f431087466589a5a177ace053))
* Addition of User Domain ([dc21ee4](https://github.com/sarafrika/elimika/commit/dc21ee4b292e6e5e1e1ccdd8934d96411ebf37d6))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([b9fee53](https://github.com/sarafrika/elimika/commit/b9fee53f0a71e8fab24abb7c03b3aad1ec3dbb55))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([6c91171](https://github.com/sarafrika/elimika/commit/6c9117189e9c6c16783a6b8b5fba6c068251d36b))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([9f0768d](https://github.com/sarafrika/elimika/commit/9f0768d832a09476ce29e8efcae889f950c1330e))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([19c63f5](https://github.com/sarafrika/elimika/commit/19c63f5b967a5238f437e0534b91506e0c417cc5))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([9987067](https://github.com/sarafrika/elimika/commit/9987067051b05e0ee01075b4eb48b666cd73e340))
* **auth:** add Google Tink dependency for EdDSA JWT validation ([107e845](https://github.com/sarafrika/elimika/commit/107e845ad4a6c0aa6bda712b247d6aaa7906c45f))
* **auth:** add Google Tink dependency for EdDSA JWT validation ([35150b9](https://github.com/sarafrika/elimika/commit/35150b9ccd0ba13291a6dc489750af76d96bf331))
* **auth:** add Google Tink dependency for EdDSA JWT validation ([0c5b76a](https://github.com/sarafrika/elimika/commit/0c5b76afff19e03c0c7922d70da0082d6fc3c503))
* automate deployment with zero-maintenance env configuration ([f2db691](https://github.com/sarafrika/elimika/commit/f2db691cec3cbac1be0762a7efedbe6119170a09))
* automate deployment with zero-maintenance env configuration ([e77fd89](https://github.com/sarafrika/elimika/commit/e77fd89dfd87aad22eece3a819df82250a07a21c))
* automate deployment with zero-maintenance env configuration ([2cb42c7](https://github.com/sarafrika/elimika/commit/2cb42c79f079e9dbb5c7652b8b49af7093fdddcf))
* automate deployment with zero-maintenance env configuration ([3131145](https://github.com/sarafrika/elimika/commit/313114516b08ef6025542ba69f6bea4544243757))
* configure SpringDoc to flatten Pageable parameters for Hey API compatibility ([a1451ca](https://github.com/sarafrika/elimika/commit/a1451ca14e38c5d900d79d446d9b3343957d7480))
* configure SpringDoc to flatten Pageable parameters for TypeScript compatibility ([f5684ab](https://github.com/sarafrika/elimika/commit/f5684abd604905e94705107c3f32496b5c008da6))
* correct CategoryRepository method signatures and add missing @Query annotation ([07b5a3c](https://github.com/sarafrika/elimika/commit/07b5a3c9ba6c79d4a76264b3f754912929247a0c))
* correct DECIMAL precision and scale for latitude/longitude columns ([fcebb53](https://github.com/sarafrika/elimika/commit/fcebb53a663674b69f3450782c1e38440e4dbe9f))
* correct foreign key reference in course_categories table ([a80fd9f](https://github.com/sarafrika/elimika/commit/a80fd9f67114d1b61f5907867ef1e517bb5a05b5))
* correct foreign key reference in course_categories table ([aa2230e](https://github.com/sarafrika/elimika/commit/aa2230eb9cd4d5431b98e6ffcbeb98cf1ef71aa3))
* correct user domain mapping duplicate insertion logic ([740068c](https://github.com/sarafrika/elimika/commit/740068c5f3460910c09a214e3518ae6d97243aef))
* correct user domain mapping duplicate insertion logic ([2c8c6da](https://github.com/sarafrika/elimika/commit/2c8c6daa12779ce177de8bb475785c2349c69c2b))
* correct user domain mapping duplicate insertion logic ([d1002ac](https://github.com/sarafrika/elimika/commit/d1002ac235bc09f3b914813c1a6046a128bb2b7e))
* Cors Error ([20805a1](https://github.com/sarafrika/elimika/commit/20805a10cab5b956ebc12a3cdf74dbe3ccc7ea2a))
* Cors Error ([81cf5b4](https://github.com/sarafrika/elimika/commit/81cf5b4faf569815532eb34435f8c6846de361ab))
* **courses:** resolve constraint violation when unpublishing courses ([0ae6105](https://github.com/sarafrika/elimika/commit/0ae61052e6d1e4e201432c0918d853ff5691e598))
* **database:** correct courses and lessons table definitions ([094301a](https://github.com/sarafrika/elimika/commit/094301a8d8c5794c6f6ead4a52c5d0f717eb98d4))
* **db:** Fixing course_categories reference from categories ([b7e9a5a](https://github.com/sarafrika/elimika/commit/b7e9a5aacb6f397c63bbcbc526b4ec6d53fabca4))
* **db:** Fixing course_categories reference from categories ([6f41b3b](https://github.com/sarafrika/elimika/commit/6f41b3b869034fdffe3ba75991d7fd0e6f365fc6))
* **db:** Fixing course_categories reference from categories ([8e69636](https://github.com/sarafrika/elimika/commit/8e69636c00b6b8ea316f497801802a75ef36b739))
* **db:** Fixing course_categories reference from categories ([30b53f8](https://github.com/sarafrika/elimika/commit/30b53f82e52c5d834454b5a72283dfdcd61f1593))
* **db:** Fixing course_categories reference from categories ([728072b](https://github.com/sarafrika/elimika/commit/728072b3c5f5b6eb71c475ba0101e46db2d1ca7b))
* **db:** Fixing course_categories reference from categories ([771e5cd](https://github.com/sarafrika/elimika/commit/771e5cd7b3c3a5d060da4648e9f4ed42c1a14a3b))
* **db:** Fixing course_categories reference from categories ([ae1817a](https://github.com/sarafrika/elimika/commit/ae1817ac7632357a7fd2aea0ceb13b3736ad182a))
* **db:** Fixing course_categories reference from categories ([f363833](https://github.com/sarafrika/elimika/commit/f36383362b382e0947460acda36a3710e476f63d))
* **db:** Fixing course_categories reference from categories ([e5ba11c](https://github.com/sarafrika/elimika/commit/e5ba11cf5e44e68c2c34e259b843435a7b411453))
* **db:** Fixing course_categories reference from categories ([c451fb9](https://github.com/sarafrika/elimika/commit/c451fb9fd9384707e98864038980fce7b76313ff))
* **db:** Fixing course_categories reference from categories ([3406c59](https://github.com/sarafrika/elimika/commit/3406c59e3354a518f11911382984e5a9ccf22662))
* **db:** Fixing course_categories reference from categories ([dc2b4da](https://github.com/sarafrika/elimika/commit/dc2b4dab2b76ae0ea2cee76aaaea2d47281ebd6f))
* **db:** Fixing course_categories reference from categories ([66e8696](https://github.com/sarafrika/elimika/commit/66e86965dd88e6409572b8dfab9930b3ef10e7c6))
* **db:** Fixing course_categories reference from categories ([f456857](https://github.com/sarafrika/elimika/commit/f4568577f74667928f43c0c0c27d8ce2dd45b026))
* **db:** Fixing course_categories reference from categories ([1db182b](https://github.com/sarafrika/elimika/commit/1db182bc9bfc730c13082a79026713c8d178ae78))
* **db:** Fixing course_categories reference from categories ([fd0c775](https://github.com/sarafrika/elimika/commit/fd0c7751a0373cfd3b9061e1569db8d61df2abe6))
* **db:** Fixing course_categories reference from categories ([500c5eb](https://github.com/sarafrika/elimika/commit/500c5eb034a2c00641c8b9b955d702739b479c3e))
* **db:** Fixing course_difficulty_table reference from difficulty_levels ([b13df35](https://github.com/sarafrika/elimika/commit/b13df35f3c8eb39ed197c80f6276087cf804c17a))
* **db:** Fixing lesson_content_types reference from content_types ([05c04fc](https://github.com/sarafrika/elimika/commit/05c04fc52f9785dc6a7b1ca5b7338c5171f31aa3))
* **db:** resolve PostgreSQL immutable function error in partial index ([ae56061](https://github.com/sarafrika/elimika/commit/ae560616de0e4dadee76b4334a491f16a3152dec))
* **db:** Rlashinship enforcement management ([bc7f0b6](https://github.com/sarafrika/elimika/commit/bc7f0b698cb797a0c58c99cc51a60e743f674981))
* Documentation metadata fixing on StudentDTO ([2b7abee](https://github.com/sarafrika/elimika/commit/2b7abeee553f42b83d6a044b3922fcc7010d822e))
* enforce UUID-based foreign key relationships across all schemas ([bd11937](https://github.com/sarafrika/elimika/commit/bd1193707101e76e100a1cdf8f3d6a6ce5519280))
* enhance OpenAPI config with multiple auth schemes and streamline server setup ([be8e333](https://github.com/sarafrika/elimika/commit/be8e3333b71f3f0b0054855da6931171fbaf14e1))
* enhance OpenAPI config with multiple auth schemes and streamline server setup ([8ef3a84](https://github.com/sarafrika/elimika/commit/8ef3a849795d20af1aac3d0daf0f53aa676c027d))
* Fixing the Instructor DTO ([5970336](https://github.com/sarafrika/elimika/commit/59703360090f04d3df883f986f047b8adf513152))
* Fixing the Instructor DTO ([1911e09](https://github.com/sarafrika/elimika/commit/1911e0904b4b9d0d900dec2070bfa6017eeff10e))
* Fixing the Instructor DTO ([8e217e1](https://github.com/sarafrika/elimika/commit/8e217e1295ecc359e264576cab3fe633696e54c7))
* Fixing the Instructor DTO ([ed5fe90](https://github.com/sarafrika/elimika/commit/ed5fe904bd14693fb034bd8e6db226fb68fad04e))
* Gender Enum Casting Fix ([1516d2b](https://github.com/sarafrika/elimika/commit/1516d2bb9a4b8b40bcead8760a0895d778733a7b))
* Gender Enum Casting Fix ([a893816](https://github.com/sarafrika/elimika/commit/a893816bdf186a130729323af46c6b76ecbbc6db))
* Gender Enum Casting Fix ([9cbb698](https://github.com/sarafrika/elimika/commit/9cbb698036dffea9d9ae93611cc06480972912ab))
* Gender Enum Casting Fix ([58c3e92](https://github.com/sarafrika/elimika/commit/58c3e920e7b593b6f176c7deb0fadadf68836f7d))
* Grant GITHUB_TOKEN write permissions for Semantic Release ([d97e4f2](https://github.com/sarafrika/elimika/commit/d97e4f2826143c804c618ed6738c92f5326c966b))
* **jpa:** implement equals and hashCode for UserSkillId composite key ([61b5151](https://github.com/sarafrika/elimika/commit/61b5151ab142d2a9a36daada341868b03cb75cfe))
* **jpa:** implement equals and hashCode for UserSkillId composite key ([f448fe6](https://github.com/sarafrika/elimika/commit/f448fe636382a27e309d81cb1327b7b84522e8f2))
* **jpa:** implement equals and hashCode for UserSkillId composite key ([468e5e3](https://github.com/sarafrika/elimika/commit/468e5e3ee940f4838f350cbdbdc19870a1481e14))
* make ContentStatus enum case-insensitive for JSON deserialization ([bf6fdd9](https://github.com/sarafrika/elimika/commit/bf6fdd954b3b6755cad36daa0af1572d9d83e8ce))
* mapping instructor fields at the entity class level ([fc01ba7](https://github.com/sarafrika/elimika/commit/fc01ba78310684aa539cc7c30c582a09f7f4fc12))
* **persistence:** Correct course status enum mapping ([3a85777](https://github.com/sarafrika/elimika/commit/3a8577752164d4c037d42a686706bf039294074d))
* Removal of deprecated property in flyway from the properties yaml file ([c92044a](https://github.com/sarafrika/elimika/commit/c92044af8fb102a8d813ef61677eafc5f4c05c9a))
* removal of direct pushing to main ([330dac2](https://github.com/sarafrika/elimika/commit/330dac2753a022b66c1273cbc1161f87c98654b5))
* remove invalid string defaultValue from boolean fields in DTOs ([4774e5c](https://github.com/sarafrika/elimika/commit/4774e5c92b5c9cc0d2f9a9a83af5511c1d0a2473))
* Remove unused and decalred JPA methods from COurse Repository ([dc8cbbd](https://github.com/sarafrika/elimika/commit/dc8cbbdd72b15d250dc62430bc6699ec105a40d3))
* Removel of unneeded ([114741b](https://github.com/sarafrika/elimika/commit/114741b8889657cf949efca24940326fc3537c3a))
* Removel of unneeded ([468b05f](https://github.com/sarafrika/elimika/commit/468b05fe94df8488a792f81688d186525e7cfac9))
* replace JPQL with native PostgreSQL queries for ContentType array operations ([224a07f](https://github.com/sarafrika/elimika/commit/224a07f8edcde552091f50c121ca66ec2ed8519e))
* replace RoleRepository.findByUsers_Id with UUID-based query ([b3ab83f](https://github.com/sarafrika/elimika/commit/b3ab83f7f5cab908844b87ac535c1850f216a102))
* resolve entity-database mapping inconsistencies and repository query errors ([fe03b29](https://github.com/sarafrika/elimika/commit/fe03b29f6b77a6e4d9d8fa80d8e07fd2089aeb63))
* resolve PostgreSQL type casting errors in string operations ([887918f](https://github.com/sarafrika/elimika/commit/887918fbdab02665a4c0bbe867bbe226b417e1c6))
* **search:** Rectify dynamic query parameter parsing and documentation ([14d7cff](https://github.com/sarafrika/elimika/commit/14d7cffb4246e96bb0778344fa2bee0954cf15d6))
* **security:** resolve circular dependency in JWT authentication converter ([fbf5a18](https://github.com/sarafrika/elimika/commit/fbf5a18f0f9764188764b0a0549fc8e0f0d5eeb8))
* Tenancy Initialization ([4250736](https://github.com/sarafrika/elimika/commit/4250736a6b0f660cc16720b2c2e99c9bb655a148))
* Update UserFactory to match new UserDTO structure ([d805409](https://github.com/sarafrika/elimika/commit/d805409c96ab4aa93a8461f55743cb1cc84f7370))
* Update UserFactory to match new UserDTO structure ([125d11c](https://github.com/sarafrika/elimika/commit/125d11c24662dc3468b895e51f271363869088d6))
* update UserRepository method to match User entity field name ([b9f9640](https://github.com/sarafrika/elimika/commit/b9f964050eb1badb9826d38b22593ce95ca8585a))
* update UserRepository method to match User entity field name ([fd7c702](https://github.com/sarafrika/elimika/commit/fd7c7024198b3be91566f067d9be74a5629cf90f))
* update website validation pattern to handle optional empty values ([6b068da](https://github.com/sarafrika/elimika/commit/6b068da53e9cd7dec3d3c832568ebcbbca0c473f))
* use exact matching for non-string fields in like operations ([b1b6426](https://github.com/sarafrika/elimika/commit/b1b6426d978b236d4aa1d17ced54f0ca7a031b05))
* **user:** Ensuring dob is persisted ([cfd2c35](https://github.com/sarafrika/elimika/commit/cfd2c35d4accacc498af80ab22e3256b871eecb4))


### Code Refactoring

* Replace boolean flags with comprehensive status workflow system ([12c5592](https://github.com/sarafrika/elimika/commit/12c5592ad9e6acea409a40f0ded49898d3da8a12))


### Features

* add admin verification and user domain management ([0a9d7ab](https://github.com/sarafrika/elimika/commit/0a9d7abee73b54f7aae14c9edeb7a33d121ad990))
* add admin verification and user domain management ([5b13da9](https://github.com/sarafrika/elimika/commit/5b13da9257b40bcf1c2ee369476855e17dbeb2c1))
* add admin verification and user domain management ([ac4e809](https://github.com/sarafrika/elimika/commit/ac4e809e7f0e473d1d0cb8d0243b0e99ab9b9731))
* add admin verification and user domain management ([1165a26](https://github.com/sarafrika/elimika/commit/1165a26f351707f7b0063c7e57e44fb83206e198))
* add admin verification and user domain management ([6a76e5c](https://github.com/sarafrika/elimika/commit/6a76e5c52078ba93160940ad3c197c6c1f5eae38))
* add automatic full_name generation for students table ([e99de41](https://github.com/sarafrika/elimika/commit/e99de41de8f842a2ab288b7614c15807cec4d5a8))
* Add complete DTO layer for course management system ([62bdc08](https://github.com/sarafrika/elimika/commit/62bdc08c358f8f2209a8901936092bc0b579849b))
* Add complete JPA entity model for course management system ([eb1a3a2](https://github.com/sarafrika/elimika/commit/eb1a3a2f052eb9636a8aa6a0245e8d4718f8d018))
* Add comprehensive course management system database schema ([b2e55c7](https://github.com/sarafrika/elimika/commit/b2e55c73f0e0487317d70b0632eec74b5150c71c))
* Add comprehensive factory classes for entity-DTO conversion ([4253c1b](https://github.com/sarafrika/elimika/commit/4253c1b8deddcfa326c33d6e523a80199ddbbeb9))
* Add comprehensive phone number validation with OpenAPI integration ([4cad414](https://github.com/sarafrika/elimika/commit/4cad414f4eb9077cf47e9ee7d5ac7170758d89d1))
* add custom URL validator with OpenAPI schema integration ([0055523](https://github.com/sarafrika/elimika/commit/00555234089180aca3bd3cfc9242d62104174683))
* add event listener for automatic user domain assignment ([fc44c9a](https://github.com/sarafrika/elimika/commit/fc44c9ac00a2616a7da80794a1580dc69fa59a44))
* add factory classes for instructor-related DTOs ([f07ba62](https://github.com/sarafrika/elimika/commit/f07ba627c91c6fe279e3ce0c7ab8243833ba44b7))
* add GlobalExceptionHandler for handling ResourceNotFoundException ([af783f3](https://github.com/sarafrika/elimika/commit/af783f3d0c58e076b6167d12417a74fe77c7f8e2))
* add InstructorDocumentService with comprehensive document management ([ba30b70](https://github.com/sarafrika/elimika/commit/ba30b70941a8208a0d78436d6762324f1fa67ae9))
* add InstructorEducationService with education-specific operations ([4530df0](https://github.com/sarafrika/elimika/commit/4530df053c95f6a79b7934ba2d6a57b93a948543))
* add InstructorExperienceService with experience management ([0511a27](https://github.com/sarafrika/elimika/commit/0511a274731445ad1d82325675baf1bdb8bbe937))
* add InstructorProfessionalMembershipService with membership management ([b4f31c6](https://github.com/sarafrika/elimika/commit/b4f31c63a21395b7cdd2180401f5d06f04fb630a))
* add InstructorSkillService with skill and proficiency management ([844571f](https://github.com/sarafrika/elimika/commit/844571f39f6d9e8a1e6301163e6718556b5650ee))
* add JPA AttributeConverters for course domain enums ([a180dee](https://github.com/sarafrika/elimika/commit/a180dee4819128957db2ea079bc1e37713797e72))
* add JsonProperty name resolution for validation errors ([a7e0eeb](https://github.com/sarafrika/elimika/commit/a7e0eeba5b1b19291178b349ef4ced0bb3993bd6))
* add manual deployment trigger with configurable options ([b547baf](https://github.com/sarafrika/elimika/commit/b547bafc890d8b4fe22b731dc10bfdfae04e51e6))
* add manual deployment trigger with configurable options ([809ecc3](https://github.com/sarafrika/elimika/commit/809ecc37673bf0b76266537ab430212b5f3d86a1))
* add manual workflow dispatch to Docker build pipeline ([744ec3a](https://github.com/sarafrika/elimika/commit/744ec3a8de89a154a01bb54cbb281b0c25a3ca7f))
* add pageable endpoint to list all users ([971c745](https://github.com/sarafrika/elimika/commit/971c745455f2934312a2b38d5d1d43eff040b465))
* add pageable endpoint to list all users ([cf8763a](https://github.com/sarafrika/elimika/commit/cf8763a68787172cd9e015cb1eba98d21f7e29e4))
* add ProficiencyLevel enum converter for JPA persistence ([3ac3fc3](https://github.com/sarafrika/elimika/commit/3ac3fc39e8acb31aa1b87f7590aa32ffe525b202))
* Add service interfaces and repositories for complete LMS architecture ([98834fd](https://github.com/sarafrika/elimika/commit/98834fd0a018646b1f2d2c30cf991250ebb2df0f))
* add smart course unpublish and lifecycle management ([ac0a57c](https://github.com/sarafrika/elimika/commit/ac0a57cb9702aa8bb189acf734dbe43dd41c4986))
* add status and message to the ResponsePageableDTO ([5e2882c](https://github.com/sarafrika/elimika/commit/5e2882c852cd168106c0c1fa3ef20cf20e5d3391))
* add timestamp field to ResponseDTO ([530b720](https://github.com/sarafrika/elimika/commit/530b7205c54d80e2e706af9ed7ba1354a5fda4f9))
* added course and lesson creation using multipart for files ([a23c9c9](https://github.com/sarafrika/elimika/commit/a23c9c981face8e2d800b28ae43cf7d94846b6c1))
* added course pricing ([f00f2dc](https://github.com/sarafrika/elimika/commit/f00f2dc46249616529dfb1a76f3ecc9b22e8e0d3))
* Added validation of phone numbers when registering Student Bio Information ([fb04db8](https://github.com/sarafrika/elimika/commit/fb04db8a5515b3bbc7fa703dbcf6f88508050f4c))
* adding a git action workflow event ([b7f5d3d](https://github.com/sarafrika/elimika/commit/b7f5d3d13a8cff1a0069f54ec992ad136f53acc6))
* Adding the fetch lesson by uuid endpoint ([6ba9c64](https://github.com/sarafrika/elimika/commit/6ba9c642300bdf9a1b96aa2724a5efabdf1a1475))
* addition of semver workflow ([b28ca86](https://github.com/sarafrika/elimika/commit/b28ca86e2e711ee90be1ed2978f545983a3d7248))
* addition of semver workflow ([8c5066a](https://github.com/sarafrika/elimika/commit/8c5066a615baf7238394bad87e334c829e17542e))
* **all:** current changes ([7d971a2](https://github.com/sarafrika/elimika/commit/7d971a23f4dfb5cbb9ca2c55fa60cd40bd41f37d))
* **all:** refactored project structure ([2275b8b](https://github.com/sarafrika/elimika/commit/2275b8bf021de327a8b882f9ace29c2f83fce849))
* **class:** add CRUD operations for class management ([bcb444c](https://github.com/sarafrika/elimika/commit/bcb444c1f20db13cd0ff1e59054ebe8eae9c5964))
* **config:** add env variable placeholders and initial Docker Compose setup ([749a15b](https://github.com/sarafrika/elimika/commit/749a15b6474d2d276b8d40760f8de4ede6898473))
* **config:** add resilient mail configuration to prevent startup failures ([ff45a39](https://github.com/sarafrika/elimika/commit/ff45a392f99bf68e3c1fb41214765ff294978674))
* **course:** add computed properties to CourseDTO with JSON serialization ([385b815](https://github.com/sarafrika/elimika/commit/385b8159a9e7768ec13c457b12f0136759b027fa))
* **course:** add ContentStatus enum with database-compatible mapping ([5b6a045](https://github.com/sarafrika/elimika/commit/5b6a045e28d2d081183e6081682707db4f3064b1))
* **course:** add course model ([f18d37f](https://github.com/sarafrika/elimika/commit/f18d37f872a7ff9ae9297d0ad5474e6fed6d3733))
* **course:** implement `CourseController` and `CourseService` ([3553f7e](https://github.com/sarafrika/elimika/commit/3553f7ee2b435def8ccb2e2144602151e54bf411))
* **course:** Implement searching for courses by name. ([531e664](https://github.com/sarafrika/elimika/commit/531e6645417fa12ce766735d1e477e61f3c1c031))
* **course:** implement update functionality ([a909b78](https://github.com/sarafrika/elimika/commit/a909b78d4753f95f947ef28d0daa86daaa0400a9))
* Create comprehensive DTOs for instructor management system ([a5db4fa](https://github.com/sarafrika/elimika/commit/a5db4fa7a4cfb369f235e7f306b5177fd8e8b574))
* enhance InstructorController with comprehensive CRUD operations for all instructor-related entities ([53f8b1c](https://github.com/sarafrika/elimika/commit/53f8b1c84c37e467b5d229911422b87a2ff2ca13))
* externalize storage folder configuration to properties ([e5c2611](https://github.com/sarafrika/elimika/commit/e5c2611fa25ce0611b23f1b26bbe984b5856405f))
* implement complete service layer with 29 Spring Boot service implementations ([1a80f1a](https://github.com/sarafrika/elimika/commit/1a80f1abaf0d520b11ffabbc4c8a330851260fcf))
* implement comprehensive course and lesson management system ([e6cb5cc](https://github.com/sarafrika/elimika/commit/e6cb5cc701d4f94a35bef54c9752d1fe400e63c4))
* implement comprehensive course management API controllers ([656e207](https://github.com/sarafrika/elimika/commit/656e20703f948cd01b541393e3a02825f4081ed0))
* implement comprehensive course management API controllers ([ea4ed2c](https://github.com/sarafrika/elimika/commit/ea4ed2c9a0e58c4824a831f5c400ec3a369d4788))
* implement getCourse and createCourse endpoints in CourseController ([4d6e0eb](https://github.com/sarafrika/elimika/commit/4d6e0eb54c478f1aaf3dc2315ff5a8b7da14630b))
* implement soft delete functionality for Course entity ([ea3ebc2](https://github.com/sarafrika/elimika/commit/ea3ebc256c96d966eaead7cf580ae0fc369f4d76))
* implement soft delete functionality in Course entity ([10d0bc6](https://github.com/sarafrika/elimika/commit/10d0bc6001034690b54e24bd92b333c6adfd862f))
* implement training center and branches functionality ([0df67cc](https://github.com/sarafrika/elimika/commit/0df67cc540dd8aa74c06c9dd3f1afb3212c17baf))
* **instructor:** add CRUD operations for instructor management ([ef231d6](https://github.com/sarafrika/elimika/commit/ef231d6b7469945eb4466d3c62df99ac90e824f8))
* **instructoravailability:** add CRUD operations for instructor availability slot management ([4799cfb](https://github.com/sarafrika/elimika/commit/4799cfb832482d8244f5c412187f13c568a99114))
* **lesson content:** allow fetching of lesson content based on the provided lessonId ([8ee45ea](https://github.com/sarafrika/elimika/commit/8ee45ea8a8e3d962c0035eeabaa96ad752ac941b))
* restructure controllers into hierarchical organization with comprehensive documentation ([8fdbf77](https://github.com/sarafrika/elimika/commit/8fdbf771b01e50967cf63cc920acbb9aad283828))
* **storage:** implement folder-based storage for profile images and course media ([005d1e8](https://github.com/sarafrika/elimika/commit/005d1e8ac811ae3dc3d9e7c2fe2d04dbe91c24d5))
* **user:** add profile image upload and update user info endpoints ([7d6268c](https://github.com/sarafrika/elimika/commit/7d6268cf75e5aff616c0253c617393d49da72299))
* **user:** add profile image upload and update user info endpoints ([0568a82](https://github.com/sarafrika/elimika/commit/0568a82c18bceaf864f4509290ee28d21510da27))


### BREAKING CHANGES

* Remove unnecessary category management endpoints in favor of standard CRUD operations

Removed endpoints:
- POST /api/v1/courses/{uuid}/categories/{categoryUuid} (add single category)
- POST /api/v1/courses/{uuid}/categories (add multiple categories)
- PUT /api/v1/courses/{uuid}/categories (replace all categories)

Rationale:
- Course creation and updates already handle multiple categories via category_uuids field
- Standard CRUD operations (POST/PUT /courses) provide all necessary functionality
- Eliminates redundant API surface and reduces maintenance overhead
- Simplifies client integration by providing single source of truth for category management

Kept essential endpoints:
- GET /api/v1/courses/{uuid}/categories (view current categories)
- DELETE /api/v1/courses/{uuid}/categories/{categoryUuid} (remove specific category)
- DELETE /api/v1/courses/{uuid}/categories (remove all categories)

Migration guide:
- Use POST /api/v1/courses with category_uuids for course creation with categories
- Use PUT /api/v1/courses/{uuid} with category_uuids for updating course categories
- Cleanup operations still available via DELETE endpoints
* Replace single category_uuid field with category_uuids array in Course API

- Add course_category_mappings junction table with proper indexing
- Remove deprecated category_uuid field from courses table and entities
- Implement CourseCategoryService for relationship management
- Add category_uuids field to CourseDTO for multiple category assignment
- Add computed category_names field for readable category display
- Update CourseController with category management endpoints
- Migrate existing category data to new junction table structure
- Add comprehensive API documentation and usage examples
* **storage:** Profile images now stored in profile_images/ folder instead of root directory
* Boolean is_published/is_active fields replaced with status enum
* New course and lesson management modules require database schema updates
* Course definition tables and data have been removed
* Course definition tables and data have been removed
* Course definition tables and data have been removed
* User response format now includes domains array
* User response format now includes domains array
* User response format now includes domains array
* User response format now includes domains array
* **security:** Default authorization changed from permitAll to authenticated for non-public endpoints

# [4.7.0](https://github.com/sarafrika/elimika/compare/v4.6.0...v4.7.0) (2025-07-26)


### Bug Fixes

* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([b9fee53](https://github.com/sarafrika/elimika/commit/b9fee53f0a71e8fab24abb7c03b3aad1ec3dbb55))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([6c91171](https://github.com/sarafrika/elimika/commit/6c9117189e9c6c16783a6b8b5fba6c068251d36b))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([9f0768d](https://github.com/sarafrika/elimika/commit/9f0768d832a09476ce29e8efcae889f950c1330e))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([19c63f5](https://github.com/sarafrika/elimika/commit/19c63f5b967a5238f437e0534b91506e0c417cc5))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([9987067](https://github.com/sarafrika/elimika/commit/9987067051b05e0ee01075b4eb48b666cd73e340))
* resolve PostgreSQL type casting errors in string operations ([887918f](https://github.com/sarafrika/elimika/commit/887918fbdab02665a4c0bbe867bbe226b417e1c6))
* **search:** Rectify dynamic query parameter parsing and documentation ([14d7cff](https://github.com/sarafrika/elimika/commit/14d7cffb4246e96bb0778344fa2bee0954cf15d6))


### Features

* add event listener for automatic user domain assignment ([fc44c9a](https://github.com/sarafrika/elimika/commit/fc44c9ac00a2616a7da80794a1580dc69fa59a44))

# [4.7.0](https://github.com/sarafrika/elimika/compare/v4.6.0...v4.7.0) (2025-07-25)


### Bug Fixes

* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([b9fee53](https://github.com/sarafrika/elimika/commit/b9fee53f0a71e8fab24abb7c03b3aad1ec3dbb55))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([6c91171](https://github.com/sarafrika/elimika/commit/6c9117189e9c6c16783a6b8b5fba6c068251d36b))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([9f0768d](https://github.com/sarafrika/elimika/commit/9f0768d832a09476ce29e8efcae889f950c1330e))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([19c63f5](https://github.com/sarafrika/elimika/commit/19c63f5b967a5238f437e0534b91506e0c417cc5))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([9987067](https://github.com/sarafrika/elimika/commit/9987067051b05e0ee01075b4eb48b666cd73e340))
* **search:** Rectify dynamic query parameter parsing and documentation ([14d7cff](https://github.com/sarafrika/elimika/commit/14d7cffb4246e96bb0778344fa2bee0954cf15d6))


### Features

* add event listener for automatic user domain assignment ([fc44c9a](https://github.com/sarafrika/elimika/commit/fc44c9ac00a2616a7da80794a1580dc69fa59a44))

# [4.7.0](https://github.com/sarafrika/elimika/compare/v4.6.0...v4.7.0) (2025-07-25)


### Bug Fixes

* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([6c91171](https://github.com/sarafrika/elimika/commit/6c9117189e9c6c16783a6b8b5fba6c068251d36b))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([9f0768d](https://github.com/sarafrika/elimika/commit/9f0768d832a09476ce29e8efcae889f950c1330e))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([19c63f5](https://github.com/sarafrika/elimika/commit/19c63f5b967a5238f437e0534b91506e0c417cc5))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([9987067](https://github.com/sarafrika/elimika/commit/9987067051b05e0ee01075b4eb48b666cd73e340))
* **search:** Rectify dynamic query parameter parsing and documentation ([14d7cff](https://github.com/sarafrika/elimika/commit/14d7cffb4246e96bb0778344fa2bee0954cf15d6))


### Features

* add event listener for automatic user domain assignment ([fc44c9a](https://github.com/sarafrika/elimika/commit/fc44c9ac00a2616a7da80794a1580dc69fa59a44))

# [4.7.0](https://github.com/sarafrika/elimika/compare/v4.6.0...v4.7.0) (2025-07-25)


### Bug Fixes

* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([19c63f5](https://github.com/sarafrika/elimika/commit/19c63f5b967a5238f437e0534b91506e0c417cc5))
* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([9987067](https://github.com/sarafrika/elimika/commit/9987067051b05e0ee01075b4eb48b666cd73e340))
* **search:** Rectify dynamic query parameter parsing and documentation ([14d7cff](https://github.com/sarafrika/elimika/commit/14d7cffb4246e96bb0778344fa2bee0954cf15d6))


### Features

* add event listener for automatic user domain assignment ([fc44c9a](https://github.com/sarafrika/elimika/commit/fc44c9ac00a2616a7da80794a1580dc69fa59a44))

# [4.7.0](https://github.com/sarafrika/elimika/compare/v4.6.0...v4.7.0) (2025-07-25)


### Bug Fixes

* adminVerified was a primitive type, converted it to a wrapper class to allow for null values ([9987067](https://github.com/sarafrika/elimika/commit/9987067051b05e0ee01075b4eb48b666cd73e340))
* **search:** Rectify dynamic query parameter parsing and documentation ([14d7cff](https://github.com/sarafrika/elimika/commit/14d7cffb4246e96bb0778344fa2bee0954cf15d6))


### Features

* add event listener for automatic user domain assignment ([fc44c9a](https://github.com/sarafrika/elimika/commit/fc44c9ac00a2616a7da80794a1580dc69fa59a44))

# [4.7.0](https://github.com/sarafrika/elimika/compare/v4.6.0...v4.7.0) (2025-07-25)


### Bug Fixes

* **search:** Rectify dynamic query parameter parsing and documentation ([14d7cff](https://github.com/sarafrika/elimika/commit/14d7cffb4246e96bb0778344fa2bee0954cf15d6))


### Features

* add event listener for automatic user domain assignment ([fc44c9a](https://github.com/sarafrika/elimika/commit/fc44c9ac00a2616a7da80794a1580dc69fa59a44))

## [4.6.1](https://github.com/sarafrika/elimika/compare/v4.6.0...v4.6.1) (2025-07-24)


### Bug Fixes

* **search:** Rectify dynamic query parameter parsing and documentation ([14d7cff](https://github.com/sarafrika/elimika/commit/14d7cffb4246e96bb0778344fa2bee0954cf15d6))

# [4.6.0](https://github.com/sarafrika/elimika/compare/v4.5.4...v4.6.0) (2025-07-22)


### Features

* add custom URL validator with OpenAPI schema integration ([0055523](https://github.com/sarafrika/elimika/commit/00555234089180aca3bd3cfc9242d62104174683))

## [4.5.4](https://github.com/sarafrika/elimika/compare/v4.5.3...v4.5.4) (2025-07-22)


### Bug Fixes

* update website validation pattern to handle optional empty values ([6b068da](https://github.com/sarafrika/elimika/commit/6b068da53e9cd7dec3d3c832568ebcbbca0c473f))

## [4.5.3](https://github.com/sarafrika/elimika/compare/v4.5.2...v4.5.3) (2025-07-22)


### Bug Fixes

* configure SpringDoc to flatten Pageable parameters for Hey API compatibility ([a1451ca](https://github.com/sarafrika/elimika/commit/a1451ca14e38c5d900d79d446d9b3343957d7480))

## [4.5.2](https://github.com/sarafrika/elimika/compare/v4.5.1...v4.5.2) (2025-07-22)


### Bug Fixes

* configure SpringDoc to flatten Pageable parameters for TypeScript compatibility ([f5684ab](https://github.com/sarafrika/elimika/commit/f5684abd604905e94705107c3f32496b5c008da6))

## [4.5.1](https://github.com/sarafrika/elimika/compare/v4.5.0...v4.5.1) (2025-07-22)


### Bug Fixes

* remove invalid string defaultValue from boolean fields in DTOs ([4774e5c](https://github.com/sarafrika/elimika/commit/4774e5c92b5c9cc0d2f9a9a83af5511c1d0a2473))

# [4.5.0](https://github.com/sarafrika/elimika/compare/v4.4.0...v4.5.0) (2025-07-21)


### Features

* add ProficiencyLevel enum converter for JPA persistence ([3ac3fc3](https://github.com/sarafrika/elimika/commit/3ac3fc39e8acb31aa1b87f7590aa32ffe525b202))

# [4.4.0](https://github.com/sarafrika/elimika/compare/v4.3.1...v4.4.0) (2025-07-21)


### Features

* add automatic full_name generation for students table ([e99de41](https://github.com/sarafrika/elimika/commit/e99de41de8f842a2ab288b7614c15807cec4d5a8))

## [4.3.1](https://github.com/sarafrika/elimika/compare/v4.3.0...v4.3.1) (2025-07-21)


### Bug Fixes

* **courses:** resolve constraint violation when unpublishing courses ([0ae6105](https://github.com/sarafrika/elimika/commit/0ae61052e6d1e4e201432c0918d853ff5691e598))

# [4.3.0](https://github.com/sarafrika/elimika/compare/v4.2.0...v4.3.0) (2025-07-18)


### Features

* externalize storage folder configuration to properties ([e5c2611](https://github.com/sarafrika/elimika/commit/e5c2611fa25ce0611b23f1b26bbe984b5856405f))

# [4.2.0](https://github.com/sarafrika/elimika/compare/v4.1.1...v4.2.0) (2025-07-18)


### Features

* add JsonProperty name resolution for validation errors ([a7e0eeb](https://github.com/sarafrika/elimika/commit/a7e0eeba5b1b19291178b349ef4ced0bb3993bd6))

## [4.1.1](https://github.com/sarafrika/elimika/compare/v4.1.0...v4.1.1) (2025-07-18)


### Bug Fixes

* Documentation metadata fixing on StudentDTO ([2b7abee](https://github.com/sarafrika/elimika/commit/2b7abeee553f42b83d6a044b3922fcc7010d822e))

# [4.1.0](https://github.com/sarafrika/elimika/compare/v4.0.0...v4.1.0) (2025-07-18)


### Features

* Added validation of phone numbers when registering Student Bio Information ([fb04db8](https://github.com/sarafrika/elimika/commit/fb04db8a5515b3bbc7fa703dbcf6f88508050f4c))

# [4.0.0](https://github.com/sarafrika/elimika/compare/v3.1.1...v4.0.0) (2025-07-18)


* refactor!: remove redundant course category management endpoints ([b9414df](https://github.com/sarafrika/elimika/commit/b9414dfeebe7a503801c3d8d9752d63fe0c2c9e7))


### BREAKING CHANGES

* Remove unnecessary category management endpoints in favor of standard CRUD operations

Removed endpoints:
- POST /api/v1/courses/{uuid}/categories/{categoryUuid} (add single category)
- POST /api/v1/courses/{uuid}/categories (add multiple categories)
- PUT /api/v1/courses/{uuid}/categories (replace all categories)

Rationale:
- Course creation and updates already handle multiple categories via category_uuids field
- Standard CRUD operations (POST/PUT /courses) provide all necessary functionality
- Eliminates redundant API surface and reduces maintenance overhead
- Simplifies client integration by providing single source of truth for category management

Kept essential endpoints:
- GET /api/v1/courses/{uuid}/categories (view current categories)
- DELETE /api/v1/courses/{uuid}/categories/{categoryUuid} (remove specific category)
- DELETE /api/v1/courses/{uuid}/categories (remove all categories)

Migration guide:
- Use POST /api/v1/courses with category_uuids for course creation with categories
- Use PUT /api/v1/courses/{uuid} with category_uuids for updating course categories
- Cleanup operations still available via DELETE endpoints

## [3.1.1](https://github.com/sarafrika/elimika/compare/v3.1.0...v3.1.1) (2025-07-18)


### Bug Fixes

* Remove unused and decalred JPA methods from COurse Repository ([dc8cbbd](https://github.com/sarafrika/elimika/commit/dc8cbbdd72b15d250dc62430bc6699ec105a40d3))

# [3.1.0](https://github.com/sarafrika/elimika/compare/v3.0.0...v3.1.0) (2025-07-18)


### Features

* add smart course unpublish and lifecycle management ([ac0a57c](https://github.com/sarafrika/elimika/commit/ac0a57cb9702aa8bb189acf734dbe43dd41c4986))

# [3.0.0](https://github.com/sarafrika/elimika/compare/v2.0.0...v3.0.0) (2025-07-18)


* feat!: implement many-to-many relationship between courses and categories ([918bb1b](https://github.com/sarafrika/elimika/commit/918bb1bdf0cebf59bfff1e779218fec490b5914a))


### BREAKING CHANGES

* Replace single category_uuid field with category_uuids array in Course API

- Add course_category_mappings junction table with proper indexing
- Remove deprecated category_uuid field from courses table and entities
- Implement CourseCategoryService for relationship management
- Add category_uuids field to CourseDTO for multiple category assignment
- Add computed category_names field for readable category display
- Update CourseController with category management endpoints
- Migrate existing category data to new junction table structure
- Add comprehensive API documentation and usage examples

# [2.0.0](https://github.com/sarafrika/elimika/compare/v1.0.1...v2.0.0) (2025-07-17)


### Features

* **storage:** implement folder-based storage for profile images and course media ([005d1e8](https://github.com/sarafrika/elimika/commit/005d1e8ac811ae3dc3d9e7c2fe2d04dbe91c24d5))


### BREAKING CHANGES

* **storage:** Profile images now stored in profile_images/ folder instead of root directory

## [1.0.1](https://github.com/sarafrika/elimika/compare/v1.0.0...v1.0.1) (2025-07-17)


### Bug Fixes

* correct DECIMAL precision and scale for latitude/longitude columns ([fcebb53](https://github.com/sarafrika/elimika/commit/fcebb53a663674b69f3450782c1e38440e4dbe9f))

# 1.0.0 (2025-07-17)


* chore!: remove course definitions from database schema and seeded data scripts ([cd34c9a](https://github.com/sarafrika/elimika/commit/cd34c9a718abf5ab09c33bb420c60f1378d2e8a6))
* refactor!: remove course definitions from database schema ([68bf69a](https://github.com/sarafrika/elimika/commit/68bf69a6468049c1716989098b2bc27b803fc8e6))
* refactor!: remove course definitions from database schema ([034d677](https://github.com/sarafrika/elimika/commit/034d6773e8be2caedae2e4782cb44abf994128ab))


### Bug Fixes

* .github action workflow fixed ([6e3d60c](https://github.com/sarafrika/elimika/commit/6e3d60c45df4474bee998c3c39facf5a44396050))
* .github action workflow fixed ([4fff73c](https://github.com/sarafrika/elimika/commit/4fff73cd3db3cd4569d54566cc49150802a093f9))
* add @Query annotations for ContentTypeRepository array operations ([601c1d4](https://github.com/sarafrika/elimika/commit/601c1d47c6ebd836c3402f04d16b67b4747b6562))
* add ContentStatus converter and update API documentation ([4f275d1](https://github.com/sarafrika/elimika/commit/4f275d12df969bd297bdad1e59af2f8770d150c1))
* add licence_no field to OrganisationDTO and factory ([f29dd66](https://github.com/sarafrika/elimika/commit/f29dd6647c9bc4348541756ee6e417adf6d5737a))
* add missing status field to TrainingProgram entity and database schema ([552e237](https://github.com/sarafrika/elimika/commit/552e237c0426d96f431087466589a5a177ace053))
* Addition of User Domain ([dc21ee4](https://github.com/sarafrika/elimika/commit/dc21ee4b292e6e5e1e1ccdd8934d96411ebf37d6))
* **auth:** add Google Tink dependency for EdDSA JWT validation ([107e845](https://github.com/sarafrika/elimika/commit/107e845ad4a6c0aa6bda712b247d6aaa7906c45f))
* **auth:** add Google Tink dependency for EdDSA JWT validation ([35150b9](https://github.com/sarafrika/elimika/commit/35150b9ccd0ba13291a6dc489750af76d96bf331))
* **auth:** add Google Tink dependency for EdDSA JWT validation ([0c5b76a](https://github.com/sarafrika/elimika/commit/0c5b76afff19e03c0c7922d70da0082d6fc3c503))
* automate deployment with zero-maintenance env configuration ([f2db691](https://github.com/sarafrika/elimika/commit/f2db691cec3cbac1be0762a7efedbe6119170a09))
* automate deployment with zero-maintenance env configuration ([e77fd89](https://github.com/sarafrika/elimika/commit/e77fd89dfd87aad22eece3a819df82250a07a21c))
* automate deployment with zero-maintenance env configuration ([2cb42c7](https://github.com/sarafrika/elimika/commit/2cb42c79f079e9dbb5c7652b8b49af7093fdddcf))
* automate deployment with zero-maintenance env configuration ([3131145](https://github.com/sarafrika/elimika/commit/313114516b08ef6025542ba69f6bea4544243757))
* correct CategoryRepository method signatures and add missing @Query annotation ([07b5a3c](https://github.com/sarafrika/elimika/commit/07b5a3c9ba6c79d4a76264b3f754912929247a0c))
* correct foreign key reference in course_categories table ([a80fd9f](https://github.com/sarafrika/elimika/commit/a80fd9f67114d1b61f5907867ef1e517bb5a05b5))
* correct foreign key reference in course_categories table ([aa2230e](https://github.com/sarafrika/elimika/commit/aa2230eb9cd4d5431b98e6ffcbeb98cf1ef71aa3))
* correct user domain mapping duplicate insertion logic ([740068c](https://github.com/sarafrika/elimika/commit/740068c5f3460910c09a214e3518ae6d97243aef))
* correct user domain mapping duplicate insertion logic ([2c8c6da](https://github.com/sarafrika/elimika/commit/2c8c6daa12779ce177de8bb475785c2349c69c2b))
* correct user domain mapping duplicate insertion logic ([d1002ac](https://github.com/sarafrika/elimika/commit/d1002ac235bc09f3b914813c1a6046a128bb2b7e))
* Cors Error ([20805a1](https://github.com/sarafrika/elimika/commit/20805a10cab5b956ebc12a3cdf74dbe3ccc7ea2a))
* Cors Error ([81cf5b4](https://github.com/sarafrika/elimika/commit/81cf5b4faf569815532eb34435f8c6846de361ab))
* **database:** correct courses and lessons table definitions ([094301a](https://github.com/sarafrika/elimika/commit/094301a8d8c5794c6f6ead4a52c5d0f717eb98d4))
* **db:** Fixing course_categories reference from categories ([b7e9a5a](https://github.com/sarafrika/elimika/commit/b7e9a5aacb6f397c63bbcbc526b4ec6d53fabca4))
* **db:** Fixing course_categories reference from categories ([6f41b3b](https://github.com/sarafrika/elimika/commit/6f41b3b869034fdffe3ba75991d7fd0e6f365fc6))
* **db:** Fixing course_categories reference from categories ([8e69636](https://github.com/sarafrika/elimika/commit/8e69636c00b6b8ea316f497801802a75ef36b739))
* **db:** Fixing course_categories reference from categories ([30b53f8](https://github.com/sarafrika/elimika/commit/30b53f82e52c5d834454b5a72283dfdcd61f1593))
* **db:** Fixing course_categories reference from categories ([728072b](https://github.com/sarafrika/elimika/commit/728072b3c5f5b6eb71c475ba0101e46db2d1ca7b))
* **db:** Fixing course_categories reference from categories ([771e5cd](https://github.com/sarafrika/elimika/commit/771e5cd7b3c3a5d060da4648e9f4ed42c1a14a3b))
* **db:** Fixing course_categories reference from categories ([ae1817a](https://github.com/sarafrika/elimika/commit/ae1817ac7632357a7fd2aea0ceb13b3736ad182a))
* **db:** Fixing course_categories reference from categories ([f363833](https://github.com/sarafrika/elimika/commit/f36383362b382e0947460acda36a3710e476f63d))
* **db:** Fixing course_categories reference from categories ([e5ba11c](https://github.com/sarafrika/elimika/commit/e5ba11cf5e44e68c2c34e259b843435a7b411453))
* **db:** Fixing course_categories reference from categories ([c451fb9](https://github.com/sarafrika/elimika/commit/c451fb9fd9384707e98864038980fce7b76313ff))
* **db:** Fixing course_categories reference from categories ([3406c59](https://github.com/sarafrika/elimika/commit/3406c59e3354a518f11911382984e5a9ccf22662))
* **db:** Fixing course_categories reference from categories ([dc2b4da](https://github.com/sarafrika/elimika/commit/dc2b4dab2b76ae0ea2cee76aaaea2d47281ebd6f))
* **db:** Fixing course_categories reference from categories ([66e8696](https://github.com/sarafrika/elimika/commit/66e86965dd88e6409572b8dfab9930b3ef10e7c6))
* **db:** Fixing course_categories reference from categories ([f456857](https://github.com/sarafrika/elimika/commit/f4568577f74667928f43c0c0c27d8ce2dd45b026))
* **db:** Fixing course_categories reference from categories ([1db182b](https://github.com/sarafrika/elimika/commit/1db182bc9bfc730c13082a79026713c8d178ae78))
* **db:** Fixing course_categories reference from categories ([fd0c775](https://github.com/sarafrika/elimika/commit/fd0c7751a0373cfd3b9061e1569db8d61df2abe6))
* **db:** Fixing course_categories reference from categories ([500c5eb](https://github.com/sarafrika/elimika/commit/500c5eb034a2c00641c8b9b955d702739b479c3e))
* **db:** Fixing course_difficulty_table reference from difficulty_levels ([b13df35](https://github.com/sarafrika/elimika/commit/b13df35f3c8eb39ed197c80f6276087cf804c17a))
* **db:** Fixing lesson_content_types reference from content_types ([05c04fc](https://github.com/sarafrika/elimika/commit/05c04fc52f9785dc6a7b1ca5b7338c5171f31aa3))
* **db:** resolve PostgreSQL immutable function error in partial index ([ae56061](https://github.com/sarafrika/elimika/commit/ae560616de0e4dadee76b4334a491f16a3152dec))
* **db:** Rlashinship enforcement management ([bc7f0b6](https://github.com/sarafrika/elimika/commit/bc7f0b698cb797a0c58c99cc51a60e743f674981))
* enforce UUID-based foreign key relationships across all schemas ([bd11937](https://github.com/sarafrika/elimika/commit/bd1193707101e76e100a1cdf8f3d6a6ce5519280))
* enhance OpenAPI config with multiple auth schemes and streamline server setup ([be8e333](https://github.com/sarafrika/elimika/commit/be8e3333b71f3f0b0054855da6931171fbaf14e1))
* enhance OpenAPI config with multiple auth schemes and streamline server setup ([8ef3a84](https://github.com/sarafrika/elimika/commit/8ef3a849795d20af1aac3d0daf0f53aa676c027d))
* Fixing the Instructor DTO ([5970336](https://github.com/sarafrika/elimika/commit/59703360090f04d3df883f986f047b8adf513152))
* Fixing the Instructor DTO ([1911e09](https://github.com/sarafrika/elimika/commit/1911e0904b4b9d0d900dec2070bfa6017eeff10e))
* Fixing the Instructor DTO ([8e217e1](https://github.com/sarafrika/elimika/commit/8e217e1295ecc359e264576cab3fe633696e54c7))
* Fixing the Instructor DTO ([ed5fe90](https://github.com/sarafrika/elimika/commit/ed5fe904bd14693fb034bd8e6db226fb68fad04e))
* Gender Enum Casting Fix ([1516d2b](https://github.com/sarafrika/elimika/commit/1516d2bb9a4b8b40bcead8760a0895d778733a7b))
* Gender Enum Casting Fix ([a893816](https://github.com/sarafrika/elimika/commit/a893816bdf186a130729323af46c6b76ecbbc6db))
* Gender Enum Casting Fix ([9cbb698](https://github.com/sarafrika/elimika/commit/9cbb698036dffea9d9ae93611cc06480972912ab))
* Gender Enum Casting Fix ([58c3e92](https://github.com/sarafrika/elimika/commit/58c3e920e7b593b6f176c7deb0fadadf68836f7d))
* Grant GITHUB_TOKEN write permissions for Semantic Release ([d97e4f2](https://github.com/sarafrika/elimika/commit/d97e4f2826143c804c618ed6738c92f5326c966b))
* **jpa:** implement equals and hashCode for UserSkillId composite key ([61b5151](https://github.com/sarafrika/elimika/commit/61b5151ab142d2a9a36daada341868b03cb75cfe))
* **jpa:** implement equals and hashCode for UserSkillId composite key ([f448fe6](https://github.com/sarafrika/elimika/commit/f448fe636382a27e309d81cb1327b7b84522e8f2))
* **jpa:** implement equals and hashCode for UserSkillId composite key ([468e5e3](https://github.com/sarafrika/elimika/commit/468e5e3ee940f4838f350cbdbdc19870a1481e14))
* make ContentStatus enum case-insensitive for JSON deserialization ([bf6fdd9](https://github.com/sarafrika/elimika/commit/bf6fdd954b3b6755cad36daa0af1572d9d83e8ce))
* mapping instructor fields at the entity class level ([fc01ba7](https://github.com/sarafrika/elimika/commit/fc01ba78310684aa539cc7c30c582a09f7f4fc12))
* **persistence:** Correct course status enum mapping ([3a85777](https://github.com/sarafrika/elimika/commit/3a8577752164d4c037d42a686706bf039294074d))
* Removal of deprecated property in flyway from the properties yaml file ([c92044a](https://github.com/sarafrika/elimika/commit/c92044af8fb102a8d813ef61677eafc5f4c05c9a))
* removal of direct pushing to main ([330dac2](https://github.com/sarafrika/elimika/commit/330dac2753a022b66c1273cbc1161f87c98654b5))
* Removel of unneeded ([114741b](https://github.com/sarafrika/elimika/commit/114741b8889657cf949efca24940326fc3537c3a))
* Removel of unneeded ([468b05f](https://github.com/sarafrika/elimika/commit/468b05fe94df8488a792f81688d186525e7cfac9))
* replace JPQL with native PostgreSQL queries for ContentType array operations ([224a07f](https://github.com/sarafrika/elimika/commit/224a07f8edcde552091f50c121ca66ec2ed8519e))
* replace RoleRepository.findByUsers_Id with UUID-based query ([b3ab83f](https://github.com/sarafrika/elimika/commit/b3ab83f7f5cab908844b87ac535c1850f216a102))
* resolve entity-database mapping inconsistencies and repository query errors ([fe03b29](https://github.com/sarafrika/elimika/commit/fe03b29f6b77a6e4d9d8fa80d8e07fd2089aeb63))
* **security:** resolve circular dependency in JWT authentication converter ([fbf5a18](https://github.com/sarafrika/elimika/commit/fbf5a18f0f9764188764b0a0549fc8e0f0d5eeb8))
* Tenancy Initialization ([4250736](https://github.com/sarafrika/elimika/commit/4250736a6b0f660cc16720b2c2e99c9bb655a148))
* Update UserFactory to match new UserDTO structure ([d805409](https://github.com/sarafrika/elimika/commit/d805409c96ab4aa93a8461f55743cb1cc84f7370))
* Update UserFactory to match new UserDTO structure ([125d11c](https://github.com/sarafrika/elimika/commit/125d11c24662dc3468b895e51f271363869088d6))
* update UserRepository method to match User entity field name ([b9f9640](https://github.com/sarafrika/elimika/commit/b9f964050eb1badb9826d38b22593ce95ca8585a))
* update UserRepository method to match User entity field name ([fd7c702](https://github.com/sarafrika/elimika/commit/fd7c7024198b3be91566f067d9be74a5629cf90f))
* **user:** Ensuring dob is persisted ([cfd2c35](https://github.com/sarafrika/elimika/commit/cfd2c35d4accacc498af80ab22e3256b871eecb4))


### Code Refactoring

* Replace boolean flags with comprehensive status workflow system ([12c5592](https://github.com/sarafrika/elimika/commit/12c5592ad9e6acea409a40f0ded49898d3da8a12))


### Features

* add admin verification and user domain management ([0a9d7ab](https://github.com/sarafrika/elimika/commit/0a9d7abee73b54f7aae14c9edeb7a33d121ad990))
* add admin verification and user domain management ([5b13da9](https://github.com/sarafrika/elimika/commit/5b13da9257b40bcf1c2ee369476855e17dbeb2c1))
* add admin verification and user domain management ([ac4e809](https://github.com/sarafrika/elimika/commit/ac4e809e7f0e473d1d0cb8d0243b0e99ab9b9731))
* add admin verification and user domain management ([1165a26](https://github.com/sarafrika/elimika/commit/1165a26f351707f7b0063c7e57e44fb83206e198))
* add admin verification and user domain management ([6a76e5c](https://github.com/sarafrika/elimika/commit/6a76e5c52078ba93160940ad3c197c6c1f5eae38))
* Add complete DTO layer for course management system ([62bdc08](https://github.com/sarafrika/elimika/commit/62bdc08c358f8f2209a8901936092bc0b579849b))
* Add complete JPA entity model for course management system ([eb1a3a2](https://github.com/sarafrika/elimika/commit/eb1a3a2f052eb9636a8aa6a0245e8d4718f8d018))
* Add comprehensive course management system database schema ([b2e55c7](https://github.com/sarafrika/elimika/commit/b2e55c73f0e0487317d70b0632eec74b5150c71c))
* Add comprehensive factory classes for entity-DTO conversion ([4253c1b](https://github.com/sarafrika/elimika/commit/4253c1b8deddcfa326c33d6e523a80199ddbbeb9))
* Add comprehensive phone number validation with OpenAPI integration ([4cad414](https://github.com/sarafrika/elimika/commit/4cad414f4eb9077cf47e9ee7d5ac7170758d89d1))
* add factory classes for instructor-related DTOs ([f07ba62](https://github.com/sarafrika/elimika/commit/f07ba627c91c6fe279e3ce0c7ab8243833ba44b7))
* add GlobalExceptionHandler for handling ResourceNotFoundException ([af783f3](https://github.com/sarafrika/elimika/commit/af783f3d0c58e076b6167d12417a74fe77c7f8e2))
* add InstructorDocumentService with comprehensive document management ([ba30b70](https://github.com/sarafrika/elimika/commit/ba30b70941a8208a0d78436d6762324f1fa67ae9))
* add InstructorEducationService with education-specific operations ([4530df0](https://github.com/sarafrika/elimika/commit/4530df053c95f6a79b7934ba2d6a57b93a948543))
* add InstructorExperienceService with experience management ([0511a27](https://github.com/sarafrika/elimika/commit/0511a274731445ad1d82325675baf1bdb8bbe937))
* add InstructorProfessionalMembershipService with membership management ([b4f31c6](https://github.com/sarafrika/elimika/commit/b4f31c63a21395b7cdd2180401f5d06f04fb630a))
* add InstructorSkillService with skill and proficiency management ([844571f](https://github.com/sarafrika/elimika/commit/844571f39f6d9e8a1e6301163e6718556b5650ee))
* add JPA AttributeConverters for course domain enums ([a180dee](https://github.com/sarafrika/elimika/commit/a180dee4819128957db2ea079bc1e37713797e72))
* add manual deployment trigger with configurable options ([b547baf](https://github.com/sarafrika/elimika/commit/b547bafc890d8b4fe22b731dc10bfdfae04e51e6))
* add manual deployment trigger with configurable options ([809ecc3](https://github.com/sarafrika/elimika/commit/809ecc37673bf0b76266537ab430212b5f3d86a1))
* add manual workflow dispatch to Docker build pipeline ([744ec3a](https://github.com/sarafrika/elimika/commit/744ec3a8de89a154a01bb54cbb281b0c25a3ca7f))
* add pageable endpoint to list all users ([971c745](https://github.com/sarafrika/elimika/commit/971c745455f2934312a2b38d5d1d43eff040b465))
* add pageable endpoint to list all users ([cf8763a](https://github.com/sarafrika/elimika/commit/cf8763a68787172cd9e015cb1eba98d21f7e29e4))
* Add service interfaces and repositories for complete LMS architecture ([98834fd](https://github.com/sarafrika/elimika/commit/98834fd0a018646b1f2d2c30cf991250ebb2df0f))
* add status and message to the ResponsePageableDTO ([5e2882c](https://github.com/sarafrika/elimika/commit/5e2882c852cd168106c0c1fa3ef20cf20e5d3391))
* add timestamp field to ResponseDTO ([530b720](https://github.com/sarafrika/elimika/commit/530b7205c54d80e2e706af9ed7ba1354a5fda4f9))
* added course and lesson creation using multipart for files ([a23c9c9](https://github.com/sarafrika/elimika/commit/a23c9c981face8e2d800b28ae43cf7d94846b6c1))
* added course pricing ([f00f2dc](https://github.com/sarafrika/elimika/commit/f00f2dc46249616529dfb1a76f3ecc9b22e8e0d3))
* adding a git action workflow event ([b7f5d3d](https://github.com/sarafrika/elimika/commit/b7f5d3d13a8cff1a0069f54ec992ad136f53acc6))
* Adding the fetch lesson by uuid endpoint ([6ba9c64](https://github.com/sarafrika/elimika/commit/6ba9c642300bdf9a1b96aa2724a5efabdf1a1475))
* addition of semver workflow ([b28ca86](https://github.com/sarafrika/elimika/commit/b28ca86e2e711ee90be1ed2978f545983a3d7248))
* addition of semver workflow ([8c5066a](https://github.com/sarafrika/elimika/commit/8c5066a615baf7238394bad87e334c829e17542e))
* **all:** current changes ([7d971a2](https://github.com/sarafrika/elimika/commit/7d971a23f4dfb5cbb9ca2c55fa60cd40bd41f37d))
* **all:** refactored project structure ([2275b8b](https://github.com/sarafrika/elimika/commit/2275b8bf021de327a8b882f9ace29c2f83fce849))
* **class:** add CRUD operations for class management ([bcb444c](https://github.com/sarafrika/elimika/commit/bcb444c1f20db13cd0ff1e59054ebe8eae9c5964))
* **config:** add env variable placeholders and initial Docker Compose setup ([749a15b](https://github.com/sarafrika/elimika/commit/749a15b6474d2d276b8d40760f8de4ede6898473))
* **config:** add resilient mail configuration to prevent startup failures ([ff45a39](https://github.com/sarafrika/elimika/commit/ff45a392f99bf68e3c1fb41214765ff294978674))
* **course:** add computed properties to CourseDTO with JSON serialization ([385b815](https://github.com/sarafrika/elimika/commit/385b8159a9e7768ec13c457b12f0136759b027fa))
* **course:** add ContentStatus enum with database-compatible mapping ([5b6a045](https://github.com/sarafrika/elimika/commit/5b6a045e28d2d081183e6081682707db4f3064b1))
* **course:** add course model ([f18d37f](https://github.com/sarafrika/elimika/commit/f18d37f872a7ff9ae9297d0ad5474e6fed6d3733))
* **course:** implement `CourseController` and `CourseService` ([3553f7e](https://github.com/sarafrika/elimika/commit/3553f7ee2b435def8ccb2e2144602151e54bf411))
* **course:** Implement searching for courses by name. ([531e664](https://github.com/sarafrika/elimika/commit/531e6645417fa12ce766735d1e477e61f3c1c031))
* **course:** implement update functionality ([a909b78](https://github.com/sarafrika/elimika/commit/a909b78d4753f95f947ef28d0daa86daaa0400a9))
* Create comprehensive DTOs for instructor management system ([a5db4fa](https://github.com/sarafrika/elimika/commit/a5db4fa7a4cfb369f235e7f306b5177fd8e8b574))
* enhance InstructorController with comprehensive CRUD operations for all instructor-related entities ([53f8b1c](https://github.com/sarafrika/elimika/commit/53f8b1c84c37e467b5d229911422b87a2ff2ca13))
* implement complete service layer with 29 Spring Boot service implementations ([1a80f1a](https://github.com/sarafrika/elimika/commit/1a80f1abaf0d520b11ffabbc4c8a330851260fcf))
* implement comprehensive course and lesson management system ([e6cb5cc](https://github.com/sarafrika/elimika/commit/e6cb5cc701d4f94a35bef54c9752d1fe400e63c4))
* implement comprehensive course management API controllers ([656e207](https://github.com/sarafrika/elimika/commit/656e20703f948cd01b541393e3a02825f4081ed0))
* implement comprehensive course management API controllers ([ea4ed2c](https://github.com/sarafrika/elimika/commit/ea4ed2c9a0e58c4824a831f5c400ec3a369d4788))
* implement getCourse and createCourse endpoints in CourseController ([4d6e0eb](https://github.com/sarafrika/elimika/commit/4d6e0eb54c478f1aaf3dc2315ff5a8b7da14630b))
* implement soft delete functionality for Course entity ([ea3ebc2](https://github.com/sarafrika/elimika/commit/ea3ebc256c96d966eaead7cf580ae0fc369f4d76))
* implement soft delete functionality in Course entity ([10d0bc6](https://github.com/sarafrika/elimika/commit/10d0bc6001034690b54e24bd92b333c6adfd862f))
* implement training center and branches functionality ([0df67cc](https://github.com/sarafrika/elimika/commit/0df67cc540dd8aa74c06c9dd3f1afb3212c17baf))
* **instructor:** add CRUD operations for instructor management ([ef231d6](https://github.com/sarafrika/elimika/commit/ef231d6b7469945eb4466d3c62df99ac90e824f8))
* **instructoravailability:** add CRUD operations for instructor availability slot management ([4799cfb](https://github.com/sarafrika/elimika/commit/4799cfb832482d8244f5c412187f13c568a99114))
* **lesson content:** allow fetching of lesson content based on the provided lessonId ([8ee45ea](https://github.com/sarafrika/elimika/commit/8ee45ea8a8e3d962c0035eeabaa96ad752ac941b))
* restructure controllers into hierarchical organization with comprehensive documentation ([8fdbf77](https://github.com/sarafrika/elimika/commit/8fdbf771b01e50967cf63cc920acbb9aad283828))
* **user:** add profile image upload and update user info endpoints ([7d6268c](https://github.com/sarafrika/elimika/commit/7d6268cf75e5aff616c0253c617393d49da72299))
* **user:** add profile image upload and update user info endpoints ([0568a82](https://github.com/sarafrika/elimika/commit/0568a82c18bceaf864f4509290ee28d21510da27))


### BREAKING CHANGES

* Boolean is_published/is_active fields replaced with status enum
* New course and lesson management modules require database schema updates
* Course definition tables and data have been removed
* Course definition tables and data have been removed
* Course definition tables and data have been removed
* User response format now includes domains array
* User response format now includes domains array
* User response format now includes domains array
* User response format now includes domains array
* **security:** Default authorization changed from permitAll to authenticated for non-public endpoints
