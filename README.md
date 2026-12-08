![Kustvakt](https://raw.githubusercontent.com/KorAP/Kustvakt/master/misc/kustvakt.png)

[![DOI](https://zenodo.org/badge/104361763.svg)](https://zenodo.org/badge/latestdoi/104361763)

Kustvakt is a user rights management component for KorAP managing access to linguistic resources (corpus data) typically bound with some licensing agreements (Diewald et al., 2016). KorAP provides user access to The Mannheim German Reference Corpus (DeReKo) at the Leibniz Institut für Deutsche Sprache (IDS Mannheim) that has complex licensing schemes with heterogenous restrictions involving access methods and purposes (Kupietz & Lüngen, 2014). To manage access to resources, Kustvakt implements query rewriting (Bański et al., 2014) and authorization using OAuth2 (Kupietz et al., 2022). User access also includes automated access through applications on behalf of users.

Kustvakt acts as a middleware in KorAP binding other components, such as [Koral](https://github.com/KorAP/Koral) a query serializer and [Krill](https://github.com/KorAP/Krill) a search component, together. As the KorAP's API provider, it provides web-services, e.g. searching and retrieving annotation data of matches, that can be used by a KorAP client, e.g. [Kalamar](https://github.com/KorAP/Kalamar) (a KorAP web user interface), [KorapSRU](https://github.com/KorAP/KorapSRU) (the CLARIN FCS endpoint for KorAP) and the [RKorAPClient](https://github.com/KorAP/RKorAPClient) (a package to access KorAP from R).


# Versions
* <b>Kustvakt lite version</b>
  
  provides basic services including search, match info, statistic and annotation services, without user and policy management.

* <b>Kustvakt full version</b>
  
  provides user and policy management and extended services, in addition to the basic services. This version requires a database (Sqlite is provided) and an LDAP system ([UnboundID InMemoryDirectoryServer](https://github.com/pingidentity/ldapsdk) is provided) for user authentication.
  
Recent changes on the project are described in the change logs (Changes files).
  

# Setup


#### Prerequisites: Jdk 21, Git, Maven 3

Clone the latest version of Kustvakt
```
git clone git@github.com:KorAP/Kustvakt.git
```

Since Kustvakt requires Krill and Koral, please install [Krill](https://github.com/KorAP/Krill) and [Koral](https://github.com/KorAP/Koral) in your maven local repository according to the required versions specified in ```Kustvakt/full/pom.xml```. For packaging Kustvakt, change into the `Kustvakt` folder.

Since  Kustvakt version v1.0, both full and lite versions have been integrated in one jar.

```
mvn clean package
```

The jar file is located in the ```target``` folder.


# Running Kustvakt Server

By default, the lite version is run when running:

```
java -jar target/Kustvakt-[version].jar    
```

To run the full version, add --full as an argument:

```
java -jar target/Kustvakt-[version].jar --full   
```

By default, Kustvakt full version runs with the example [kustvakt.conf](https://github.com/KorAP/Kustvakt/blob/master/src/main/resources/kustvakt.conf) configuration file included. The lite version uses [kustvakt-lite.conf](https://github.com/KorAP/Kustvakt/blob/master/src/main/resources/kustvakt-lite.conf) instead. See [Customizing kustvakt configuration](https://github.com/KorAP/Kustvakt/edit/master/README.md#customizing-kustvakt-configuration). 


Kustvakt full version requires a Krill index and an [LDAP configuration](https://github.com/KorAP/Kustvakt/wiki/LDAP-Setting). By default, Kustvakt uses the [sample-index](https://github.com/KorAP/Kustvakt/tree/master/sample-index) located at the same directory of the jar file, and [the embedded LDAP server](https://github.com/KorAP/Kustvakt/blob/master/src/main/resources/embedded-ldap-example.conf) example.


### Running Kustvakt with a custom Spring XML configuration

Kustvakt can be run using an external Spring XML configuration file, e.g. using test-config-icc.xml located in data folder:

```
java -jar target/Kustvakt-[version].jar --full --spring-config data/test-config-icc.xml 
```

### Running Kustvakt with Docker

Kustvakt is available at Docker Hub. Please see the instructions to run the Kustvakt container at the [DockerHub page](https://hub.docker.com/r/korap/kustvakt).

The Docker image uses a compact Java 25 runtime linked from Corretto
25.0.5.1.2, which includes the fix for CVE-2026-114938 (Java4Shell).
Base images are pinned by digest, and Maven tests run on the linked runtime's
module set. The final image remains glibc-based for compatibility with older
Docker hosts and SQLite. TLS, LDAP, locale and JVM diagnostic support are
retained; the compiler and Maven are confined to the build stages.

For a preview image, pass `KRILL_REVISION` with the full commit hash of a
Krill Gerrit patch set and `KRILL_VERSION` with that revision's Maven
version. The image builds the server dependency and indexer from the same
revision. Release builds continue to use the Krill release specified in
`pom.xml`.

The checked-in test indexes (`sample-index`, `wiki-index`) are Lucene 10
indexes for Krill 1.x. A preview build against a Krill with another index
format can pass `KUSTVAKT_SKIP_TESTS=true` and be tested separately with an
index built by that Krill.

### Upgrading an index of Kustvakt 1.x to v2.0 and later

Kustvakt 2.0 uses Krill 1.0 (Lucene 10) and cannot use indexes built for
Kustvakt 1.x (Krill 0.x, Lucene 5). With such an index, searches fail, and
Kustvakt explains in its log (`data/logs/kustvakt.log`) how to upgrade the
index.

You do not need the KorAP JSON files the index was built from: the
[index upgrade tool of Krill](https://github.com/KorAP/Krill#upgrading-to-krill-10)
converts the index itself. It leaves the old index unchanged, writes the new
index next to it (`<index>-krill-1.0`) and checks that the new index has
exactly the same documents. It needs about twice the size of the old index as
free space (it does not start otherwise) and takes about three hours for an
index of 1 billion tokens on 12 cores. In the examples, the index is
`/opt/korap/index`.

#### With Java

All you need is Java 25 or later. Download the tool from the
[latest Krill release](https://github.com/KorAP/Krill/releases/latest), check
whether the index has to be upgraded, and upgrade it:

```shell
curl -LO https://github.com/KorAP/Krill/releases/latest/download/krill-index-upgrade.jar
java -jar krill-index-upgrade.jar check /opt/korap/index
java -jar krill-index-upgrade.jar upgrade /opt/korap/index
```

`check` prints what it found and exits with 0 for an index of Kustvakt 2.x
(nothing to do) or with 3 for an index of Kustvakt 1.x (upgrade it).
`upgrade` writes the new index to `/opt/korap/index-krill-1.0`; to write it
elsewhere, add the new index directory, e.g.
`java -jar krill-index-upgrade.jar upgrade /opt/korap/index /data/index-new`.

#### With Docker

The tool is also in the Docker image of Kustvakt. Mount the directory that
*contains* the index, as the new index is written next to it, and run the
upgrade as the owner of that directory:

```shell
docker run --rm -v /opt/korap:/data:ro korap/kustvakt:2.0.1 \
  krill-index-upgrade.jar check /data/index
docker run --rm --user "$(id -u):$(id -g)" -v /opt/korap:/data korap/kustvakt:2.0.1 \
  krill-index-upgrade.jar upgrade /data/index
```

#### After the upgrade

Use `/opt/korap/index-krill-1.0` as the index of Kustvakt 2 (e.g. with
`krill.indexDir`, or mount it as `/kustvakt/index` in Docker) and start
Kustvakt 2. Keep the old index until Kustvakt 2 works with the new one, as
only Kustvakt 1.x can use the old index.

### Migrating Docker deployments to v1.0 and later

Since v1.0, there is only one Docker image for both versions. The tags `korap/kustvakt:[version]` and `korap/kustvakt:[version]-full` refer to the same image, which runs the **lite** version by default, i.e. without authentication and access policies. The tag `latest-full` is no longer updated and still points to a pre-1.0 full image.

Deployments of the full version therefore need to be adjusted:

1. Start the full version explicitly, e.g. in `compose.yaml`:

   ```yaml
   kustvakt:
     image: "korap/kustvakt:[version]"
     command: ["Kustvakt.jar", "--full"]
   ```

2. Kustvakt reads its configuration from `/kustvakt/data/kustvakt.conf` (lite: `/kustvakt/data/kustvakt-lite.conf`), where the image provides defaults adapted to Docker. A configuration mounted at the former location `/kustvakt/kustvakt.conf` is ignored.

3. If a host directory is mounted at `/kustvakt/data` to persist the database (`db.sqlite`) and the super client file (`super_client_info`), it hides these defaults and Kustvakt falls back to the configuration in the jar, which does not fit the container (e.g. `krill.indexDir = sample-index`). In this case, copy the image's configuration to the host directory and adjust it there (e.g. `ldap.config`, `availability.regex.*`):

   ```
   docker run --rm --entrypoint cat korap/kustvakt:[version] /kustvakt/data/kustvakt.conf > data/kustvakt.conf
   ```

4. Make sure Kustvakt and Kalamar use the same `super_client_info`, e.g. by sharing the mounted data folder.

To check which version is running, look for `Loading kustvakt configuration from data/kustvakt.conf` (not `kustvakt-lite.conf`) in `data/logs/kustvakt.log`. The lite version also creates `data/liteDB.sqlite` instead of `data/db.sqlite`. In the full version, searches without login contain the rewrite comment `Free corpus access policy has been added.`


### Generating an OAuth2 super client

An OAuth2 super client is required to be able to use web services that require user authentication. Kustvakt can generate a super client automatically. See  [Setting Initial Super Client for User Authentication](https://github.com/KorAP/Kustvakt/wiki/Setting-Initial-Super-Client-for-User-Authentication). 


# Web-services

All web-services including their usage examples are described in the [wiki](https://github.com/KorAP/Kustvakt/wiki).

Some request examples:

* search

```
curl 'http://localhost:8089/api/v1.0/search?q=Wasser&ql=poliqarp'
```

* search public metadata

```
curl 'http://localhost:8089/api/v1.0/search?q=Wasser&ql=poliqarp&fields=textSigle,title,availablility&access-rewrite-disabled=true'
```

* match info

```
curl 'http://localhost:8089/api/v1.0/corpus/GOE/AGA/01784/p4145-4146?foundry=opennlp'
```



# Shutting down Kustvakt Server

Kustvakt server can be shut down by sending a POST request with a shutdown token. When Kustvakt server is started, a shutdown token is automatically generated and written to a ```shutdownToken``` file with the following format:

```
token=[shutdown-token]
```

A shutdown request can be sent as follows.

```
curl -H "Content-Type: application/x-www-form-urlencoded" 
"http://localhost:8089/shutdown" -d @shutdownToken  
```

# Customizing Kustvakt configuration

Copy the default Kustvakt configuration file ([kustvakt.conf](https://github.com/KorAP/Kustvakt/blob/master/src/main/resources/kustvakt.conf)  or [kustvakt-lite.conf](https://github.com/KorAP/Kustvakt/blob/master/src/main/resources/kustvakt-lite.conf), to the data folder at the project directory. Please do not change the name of the configuration file.

### Setting Index Directory

Set krill.indexDir in the configuration file to the location of your Krill index (relative path to the jar). In Kustvakt's root directory, there is a sample index, e.g.

```krill.indexDir = sample-index```


### Changing Kustvakt Server Port and Host

	server.port = 8089
	server.host = localhost

### Setting Default Foundries

The following properties define the default foundries used for specific layers. 
For instance in a rewrite, a default foundry may be added to a Koral query
missing a foundry.   
   

	default.foundry.partOfSpeech = tt
	default.foundry.lemma = tt
	default.foundry.orthography = opennlp
	default.foundry.dependency = malt
	default.foundry.constituent = corenlp
	default.foundry.morphology = marmot
	default.foundry.surface = base



### Advanced Setup

Advanced setup such as LDAP configurations, setting a test environment, database properties and mail configurations for email notifications, are described in the [wiki](https://github.com/KorAP/Kustvakt/wiki).

# License

Kustvakt is published under the [BSD-2 License](https://raw.githubusercontent.com/KorAP/Kustvakt/master/LICENSE). It is developed as part of [KorAP](https://korap.ids-mannheim.de/), the Corpus Analysis Platform at the [Leibniz Institute for the German Language (IDS)](https://www.ids-mannheim.de/),
member of the [Leibniz Association](https://www.leibniz-gemeinschaft.de).

# Contributions

Contributions to Kustvakt are very welcome!

Ideally, any contributions should be committed via [KorAP Gerrit server](https://korap.ids-mannheim.de/gerrit/) to facilitate code reviewing (see [Gerrit Code Review - A Quick Introduction](https://korap.ids-mannheim.de/gerrit/Documentation/intro-quick.html)). However, we are also happy to accept comments and pull requests via GitHub.

Please note that unless you explicitly state otherwise any contribution intentionally submitted for inclusion into Kustvakt shall –	
as Kustvakt itself – be under the [BSD-2 License](https://raw.githubusercontent.com/KorAP/Kustvakt/master/LICENSE).

# Publication

Margaretha Illig, Eliza / Diewald, Nils / Kamocki, Paweł/Kupietz, Marc (2025): Managing Access to Language Resources in a Corpus Analysis Platform. In: Kontino, Thalassia / Vandeghinste, Vincent (Eds.): Selected papers from the CLARIN Annual Conference 2024. Barcelona, Spain, 15–17 October 2024. (Linköping Electronic Conference Proceedings 216) Linköping: Linköping University Electronic Press, 2025. P. 101-112. https://doi.org/10.3384/ecp216.09

Margaretha Illig, Eliza / Diewald, Nils / Kamocki, Paweł / Kupietz, Marc (2024):
Managing Access to Language Resources in a Corpus Analysis Platform. In: Vandeghinste, Vincent / Kontino, Thalassia (Eds.): CLARIN Annual Conference Proceedings. Barcelona: CLARIN. P. 163-167.  

Kupietz, Marc / Diewald, Nils / Margaretha, Eliza (2022): Building Paths to Corpus Data. A Multi-Level Least Effort and Maximum Return Approach. In: Fišer, Darja / Witt, Andreas (Eds.): CLARIN: The Infrastructure for Language Resources, Berlin, Boston: De Gruyter, 2022, P. 163-190. https://doi.org/10.1515/9783110767377-007

Diewald, Nils / Hanl, Michael / Margaretha, Eliza / Bingel, Joachim / Kupietz, Marc / Bański, Piotr / Witt, Andreas (2016): KorAP Architecture – Diving in the Deep Sea of Corpus Data. In: Calzolari, Nicoletta / Choukri, Khalid / Declerck, Thierry / Goggi, Sara/Grobelnik, Marko / Maegaard, Bente / Mariani, Joseph / Mazo, Helene / Moreno, Asuncion / Odijk, Jan / Piperidis, Stelios (Eds.): Proceedings of the Tenth International Conference on Language Resources and Evaluation (LREC 2016), Portorož, Slovenia. Paris: European Language Resources Association (ELRA), 2016. P. 3586-3591. 

Bański, Piotr / Diewald, Nils, Hanl, Michael, Kupietz, Marc / Witt, Andreas (2014): Access Control by Query Rewriting. The Case of KorAP. In: Proceedings of the Ninth Conference on International Language Resources and Evaluation (LREC’14). European Language Resources Association (ELRA), 2014. P. 3817-3822.


# References

Kupietz, Marc/Lüngen, Harald (2014): Recent Developments in DeReKo. In: Calzolari, Nicoletta et al. (eds.): Proceedings of the Ninth International Conference on Language Resources and Evaluation (LREC'14). Reykjavik: ELRA, 2378-2385.
