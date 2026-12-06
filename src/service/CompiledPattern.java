package service;

import automata.DFA;
import automata.NFA;
import regex.RegexParser.ParsedRegex;

/** Satu regex yang sudah dikompilasi: hasil parsing, ε-NFA, dan DFA-nya. */
public record CompiledPattern(ParsedRegex parsed, NFA nfa, DFA dfa) {}
