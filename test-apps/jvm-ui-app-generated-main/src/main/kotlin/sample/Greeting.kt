package sample

class Greeting {
    fun log() {
        println("Main source")
    }
}

// DELETE THIS ONE
fun main(args: Array<String>) {
    Greeting().log()
}